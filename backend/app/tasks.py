import os
from celery import Celery
from .database import SessionLocal
from .models import ProcessingJob, Project
from .services.pipeline import build_ffmpeg_reframe_command, execute_ffmpeg

REDIS_URL = os.getenv("REDIS_URL", "redis://localhost:6379/0")
celery_app = Celery("clipforge", broker=REDIS_URL, backend=REDIS_URL)


@celery_app.task(name="clipforge.render_clip_task")
def render_clip_task(
    job_id: str,
    project_id: str,
    input_path: str,
    output_path: str,
    start_sec: float,
    duration_sec: float,
    crop_x: float,
    aspect_ratio: str,
    brightness: float,
    contrast: float,
    saturation: float,
    srt_path: str | None = None,
    codec: str = "H264",
):
    db = SessionLocal()
    try:
        job = db.query(ProcessingJob).filter(ProcessingJob.id == job_id).first()
        if job:
            job.status = "RUNNING"
            job.progress = 0.4
            job.message = "Rendering vertical clip with FFmpeg"
            db.commit()

        cmd = build_ffmpeg_reframe_command(
            input_path=input_path,
            output_path=output_path,
            start_sec=start_sec,
            duration_sec=duration_sec,
            crop_x_norm=crop_x,
            aspect_ratio=aspect_ratio,
            brightness=brightness,
            contrast=contrast,
            saturation=saturation,
            srt_path=srt_path,
            codec=codec,
        )
        ok, log = execute_ffmpeg(cmd)

        if job:
            job.status = "COMPLETED" if ok else "FAILED"
            job.progress = 1.0 if ok else 0.0
            job.message = "Render finished" if ok else f"FFmpeg error: {log}"
            db.commit()
        project = db.query(Project).filter(Project.id == project_id).first()
        if project and ok:
            project.status = "COMPLETED"
            project.progress = 1.0
            db.commit()
        return {"ok": ok, "output": output_path}
    finally:
        db.close()
