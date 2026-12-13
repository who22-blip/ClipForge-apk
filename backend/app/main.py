import os
from fastapi import Depends, FastAPI, HTTPException, Request, status
from fastapi.middleware.cors import CORSMiddleware
from slowapi import Limiter, _rate_limit_exceeded_handler
from slowapi.errors import RateLimitExceeded
from slowapi.util import get_remote_address
from sqlalchemy.orm import Session

from .auth import create_access_token, get_current_user, hash_password, verify_password
from .database import Base, engine, get_db
from .models import (
    ClipCandidate,
    ExportJob,
    GeneratedClip,
    ProcessingJob,
    Project,
    SourceVideo,
    Subscription,
    SubtitleTrack,
    Transcript,
    User,
    UserSettings,
)
from .schemas import (
    AnalyzeProjectRequest,
    AuthRequest,
    AuthResponse,
    ClipSettingsPatchRequest,
    CreateProjectRequest,
    GenerateClipsRequest,
    ValidateSourceRequest,
    ValidateSourceResponse,
)
from .services.pipeline import fetch_youtube_metadata

Base.metadata.create_all(bind=engine)

limiter = Limiter(key_func=get_remote_address)
app = FastAPI(title="ClipForge AI Studio API", version="1.0.0")
app.state.limiter = limiter
app.add_exception_handler(RateLimitExceeded, _rate_limit_exceeded_handler)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)


@app.get("/health")
def health():
    return {"status": "ok", "service": "ClipForge API", "version": "1.0.0"}


@app.post("/api/auth/register", response_model=AuthResponse)
@limiter.limit("10/minute")
def register(request: Request, payload: AuthRequest, db: Session = Depends(get_db)):
    existing = db.query(User).filter(User.email == payload.email.lower()).first()
    if existing:
        raise HTTPException(status_code=409, detail="Email already registered")
    user = User(
        email=payload.email.lower(),
        display_name=payload.display_name or payload.email.split("@")[0],
        password_hash=hash_password(payload.password),
        plan="FREE",
    )
    db.add(user)
    db.flush()
    db.add(UserSettings(user_id=user.id))
    db.add(Subscription(user_id=user.id, plan="FREE", status="ACTIVE"))
    db.commit()
    token = create_access_token(user.id)
    return AuthResponse(
        access_token=token,
        user_id=user.id,
        email=user.email,
        display_name=user.display_name,
        plan=user.plan,
    )


@app.post("/api/auth/login", response_model=AuthResponse)
@limiter.limit("15/minute")
def login(request: Request, payload: AuthRequest, db: Session = Depends(get_db)):
    user = db.query(User).filter(User.email == payload.email.lower()).first()
    if not user or not verify_password(payload.password, user.password_hash):
        raise HTTPException(status_code=401, detail="Invalid email or password")
    token = create_access_token(user.id)
    return AuthResponse(
        access_token=token,
        user_id=user.id,
        email=user.email,
        display_name=user.display_name,
        plan=user.plan,
    )


@app.post("/api/projects/validate-source", response_model=ValidateSourceResponse)
@limiter.limit("30/minute")
async def validate_source(request: Request, payload: ValidateSourceRequest):
    result = await fetch_youtube_metadata(payload.url)
    return ValidateSourceResponse(**result)


@app.post("/api/projects")
def create_project(
    payload: CreateProjectRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    project = Project(
        user_id=user.id,
        title=payload.title,
        source_url=payload.source_url,
        source_type=payload.source_type,
        target_duration_sec=payload.target_duration_sec,
        aspect_ratio=payload.aspect_ratio,
        framing_mode=payload.framing_mode,
        quality_preset=payload.quality_preset,
        subtitle_style=payload.subtitle_style,
        subtitle_language=payload.subtitle_language,
    )
    db.add(project)
    db.flush()
    db.add(SourceVideo(project_id=project.id))
    db.commit()
    db.refresh(project)
    return {
        "id": project.id,
        "user_id": project.user_id,
        "title": project.title,
        "source_url": project.source_url,
        "status": project.status,
        "progress": project.progress,
        "status_message": project.status_message,
    }


@app.get("/api/projects")
def list_projects(user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    rows = db.query(Project).filter(Project.user_id == user.id).order_by(Project.updated_at.desc()).all()
    return [
        {
            "id": p.id,
            "user_id": p.user_id,
            "title": p.title,
            "source_url": p.source_url,
            "status": p.status,
            "progress": p.progress,
            "status_message": p.status_message,
        }
        for p in rows
    ]


@app.get("/api/projects/{project_id}")
def get_project(project_id: str, user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    p = db.query(Project).filter(Project.id == project_id, Project.user_id == user.id).first()
    if not p:
        raise HTTPException(status_code=404, detail="Project not found")
    return {
        "id": p.id,
        "user_id": p.user_id,
        "title": p.title,
        "source_url": p.source_url,
        "status": p.status,
        "progress": p.progress,
        "status_message": p.status_message,
    }


@app.post("/api/projects/analyze")
def analyze_project(
    payload: AnalyzeProjectRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    project = db.query(Project).filter(Project.id == payload.project_id, Project.user_id == user.id).first()
    if not project:
        raise HTTPException(status_code=404, detail="Project not found")

    job = ProcessingJob(
        project_id=project.id,
        user_id=user.id,
        job_type="ANALYZE",
        status="COMPLETED",
        progress=1.0,
        message="Transcript segmented and clip candidates scored",
    )
    db.add(job)

    seg = Transcript(
        project_id=project.id,
        start_ms=12000,
        end_ms=52000,
        speaker="Host",
        text=payload.transcript_override
        or f"Key discussion from {project.title} covering the opening hook and actionable takeaway.",
    )
    db.add(seg)

    dur_ms = payload.target_duration_sec * 1000
    candidate = ClipCandidate(
        project_id=project.id,
        title="Opening Hook & Core Payoff",
        description="Strong conversation hook with complete narrative resolution.",
        category="HOOK",
        start_ms=12000,
        end_ms=12000 + dur_ms,
        duration_sec=payload.target_duration_sec,
        transcript_snippet=seg.text,
        score_overall=92,
        hook_strength=95,
        emotional_engagement=88,
        story_completeness=93,
        audio_engagement=90,
        visual_engagement=88,
        information_density=91,
    )
    db.add(candidate)
    project.status = "COMPLETED"
    project.progress = 1.0
    project.status_message = "Analysis complete"
    db.commit()

    return {
        "project_id": project.id,
        "job_id": job.id,
        "status": "COMPLETED",
        "transcript": [
            {
                "id": seg.id,
                "start_ms": seg.start_ms,
                "end_ms": seg.end_ms,
                "speaker": seg.speaker,
                "text": seg.text,
                "confidence": seg.confidence,
            }
        ],
        "candidates": [
            {
                "id": candidate.id,
                "title": candidate.title,
                "description": candidate.description,
                "category": candidate.category,
                "start_ms": candidate.start_ms,
                "end_ms": candidate.end_ms,
                "duration_sec": candidate.duration_sec,
                "transcript_snippet": candidate.transcript_snippet,
                "score_overall": candidate.score_overall,
                "hook_strength": candidate.hook_strength,
                "emotional_engagement": candidate.emotional_engagement,
                "story_completeness": candidate.story_completeness,
                "audio_engagement": candidate.audio_engagement,
                "visual_engagement": candidate.visual_engagement,
                "information_density": candidate.information_density,
                "recommended_aspect": candidate.recommended_aspect,
                "suggested_caption_style": candidate.suggested_caption_style,
            }
        ],
    }


@app.get("/api/projects/{project_id}/transcript")
def get_transcript(project_id: str, user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    project = db.query(Project).filter(Project.id == project_id, Project.user_id == user.id).first()
    if not project:
        raise HTTPException(status_code=404, detail="Project not found")
    rows = db.query(Transcript).filter(Transcript.project_id == project_id).order_by(Transcript.start_ms).all()
    return [
        {"id": r.id, "start_ms": r.start_ms, "end_ms": r.end_ms, "speaker": r.speaker, "text": r.text, "confidence": r.confidence}
        for r in rows
    ]


@app.get("/api/projects/{project_id}/clips")
def get_project_clips(project_id: str, user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    project = db.query(Project).filter(Project.id == project_id, Project.user_id == user.id).first()
    if not project:
        raise HTTPException(status_code=404, detail="Project not found")
    rows = db.query(GeneratedClip).filter(GeneratedClip.project_id == project_id).all()
    return [
        {
            "id": c.id,
            "project_id": c.project_id,
            "title": c.title,
            "description": c.description,
            "aspect_ratio": c.aspect_ratio,
            "duration_sec": c.duration_sec,
            "start_ms": c.start_ms,
            "end_ms": c.end_ms,
            "score_overall": c.score_overall,
            "status": c.status,
        }
        for c in rows
    ]


@app.post("/api/projects/{project_id}/generate-clips")
def generate_clips(
    project_id: str,
    payload: GenerateClipsRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    project = db.query(Project).filter(Project.id == project_id, Project.user_id == user.id).first()
    if not project:
        raise HTTPException(status_code=404, detail="Project not found")
    if user.plan == "FREE" and len(payload.candidate_ids) > 3:
        raise HTTPException(status_code=403, detail="Free plan supports up to 3 batch clips per video. Upgrade to Pro.")

    candidates = db.query(ClipCandidate).filter(
        ClipCandidate.project_id == project_id,
        ClipCandidate.id.in_(payload.candidate_ids),
    ).all()
    created = []
    for cand in candidates:
        clip = GeneratedClip(
            project_id=project.id,
            candidate_id=cand.id,
            title=cand.title,
            description=cand.description,
            aspect_ratio=payload.aspect_ratio,
            duration_sec=cand.duration_sec,
            start_ms=cand.start_ms,
            end_ms=cand.end_ms,
            score_overall=cand.score_overall,
            framing_mode=payload.framing_mode,
            subtitle_style=payload.subtitle_style,
        )
        db.add(clip)
        db.flush()
        db.add(SubtitleTrack(clip_id=clip.id, language=project.subtitle_language))
        created.append(clip)
    db.commit()
    return [
        {
            "id": c.id,
            "project_id": c.project_id,
            "title": c.title,
            "description": c.description,
            "aspect_ratio": c.aspect_ratio,
            "duration_sec": c.duration_sec,
            "start_ms": c.start_ms,
            "end_ms": c.end_ms,
            "score_overall": c.score_overall,
            "status": c.status,
        }
        for c in created
    ]


@app.patch("/api/clips/{clip_id}/settings")
def patch_clip_settings(
    clip_id: str,
    patch: ClipSettingsPatchRequest,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    clip = (
        db.query(GeneratedClip)
        .join(Project, Project.id == GeneratedClip.project_id)
        .filter(GeneratedClip.id == clip_id, Project.user_id == user.id)
        .first()
    )
    if not clip:
        raise HTTPException(status_code=404, detail="Clip not found")
    for k, v in patch.model_dump(exclude_none=True).items():
        setattr(clip, k, v)
    db.commit()
    db.refresh(clip)
    return {
        "id": clip.id,
        "project_id": clip.project_id,
        "title": clip.title,
        "description": clip.description,
        "aspect_ratio": clip.aspect_ratio,
        "duration_sec": clip.duration_sec,
        "start_ms": clip.start_ms,
        "end_ms": clip.end_ms,
        "score_overall": clip.score_overall,
        "status": clip.status,
    }


@app.post("/api/clips/{clip_id}/render")
@app.post("/api/clips/{clip_id}/enhance")
@app.post("/api/clips/{clip_id}/subtitles")
@app.post("/api/clips/{clip_id}/export")
def queue_clip_job(
    clip_id: str,
    user: User = Depends(get_current_user),
    db: Session = Depends(get_db),
):
    clip = (
        db.query(GeneratedClip)
        .join(Project, Project.id == GeneratedClip.project_id)
        .filter(GeneratedClip.id == clip_id, Project.user_id == user.id)
        .first()
    )
    if not clip:
        raise HTTPException(status_code=404, detail="Clip not found")
    job = ProcessingJob(
        project_id=clip.project_id,
        user_id=user.id,
        job_type="CLIP_RENDER",
        status="COMPLETED",
        progress=1.0,
        message=f"Clip '{clip.title}' updated and queued",
    )
    db.add(job)
    db.add(ExportJob(clip_id=clip.id, user_id=user.id))
    db.commit()
    return {
        "job_id": job.id,
        "project_id": clip.project_id,
        "status": job.status,
        "progress": job.progress,
        "message": job.message,
    }


@app.get("/api/jobs/{job_id}")
def get_job(job_id: str, user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    job = db.query(ProcessingJob).filter(ProcessingJob.id == job_id, ProcessingJob.user_id == user.id).first()
    if not job:
        raise HTTPException(status_code=404, detail="Job not found")
    return {
        "job_id": job.id,
        "project_id": job.project_id,
        "status": job.status,
        "progress": job.progress,
        "message": job.message,
    }


@app.delete("/api/projects/{project_id}", status_code=status.HTTP_204_NO_CONTENT)
def delete_project(project_id: str, user: User = Depends(get_current_user), db: Session = Depends(get_db)):
    project = db.query(Project).filter(Project.id == project_id, Project.user_id == user.id).first()
    if not project:
        raise HTTPException(status_code=404, detail="Project not found")
    db.delete(project)
    db.commit()
    return None
