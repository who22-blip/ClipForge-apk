import uuid
from datetime import datetime, timezone
from sqlalchemy import Boolean, DateTime, Float, ForeignKey, Integer, String, Text
from sqlalchemy.orm import Mapped, mapped_column, relationship
from .database import Base


def utcnow():
    return datetime.now(timezone.utc)


def new_id():
    return str(uuid.uuid4())


class User(Base):
    __tablename__ = "users"
    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=new_id)
    email: Mapped[str] = mapped_column(String(255), unique=True, index=True, nullable=False)
    display_name: Mapped[str] = mapped_column(String(120), nullable=False)
    password_hash: Mapped[str] = mapped_column(String(255), nullable=False)
    plan: Mapped[str] = mapped_column(String(24), default="FREE")
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=utcnow)

    projects = relationship("Project", back_populates="user", cascade="all, delete-orphan")


class Project(Base):
    __tablename__ = "projects"
    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=new_id)
    user_id: Mapped[str] = mapped_column(ForeignKey("users.id", ondelete="CASCADE"), index=True)
    title: Mapped[str] = mapped_column(String(255), nullable=False)
    source_url: Mapped[str] = mapped_column(String(1024), nullable=False)
    source_type: Mapped[str] = mapped_column(String(64), default="YOUTUBE_OEMBED")
    status: Mapped[str] = mapped_column(String(40), default="CREATED")
    progress: Mapped[float] = mapped_column(Float, default=0.0)
    status_message: Mapped[str] = mapped_column(String(255), default="Created")
    target_duration_sec: Mapped[int] = mapped_column(Integer, default=45)
    aspect_ratio: Mapped[str] = mapped_column(String(32), default="VERTICAL_9_16")
    framing_mode: Mapped[str] = mapped_column(String(48), default="ACTIVE_SPEAKER")
    quality_preset: Mapped[str] = mapped_column(String(32), default="STANDARD")
    subtitle_style: Mapped[str] = mapped_column(String(48), default="VIRAL_SHORTS")
    subtitle_language: Mapped[str] = mapped_column(String(48), default="English")
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=utcnow, onupdate=utcnow)

    user = relationship("User", back_populates="projects")
    source_video = relationship("SourceVideo", uselist=False, cascade="all, delete-orphan")


class SourceVideo(Base):
    __tablename__ = "source_videos"
    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=new_id)
    project_id: Mapped[str] = mapped_column(ForeignKey("projects.id", ondelete="CASCADE"), index=True)
    youtube_video_id: Mapped[str | None] = mapped_column(String(32), nullable=True)
    channel_name: Mapped[str] = mapped_column(String(255), default="")
    thumbnail_url: Mapped[str | None] = mapped_column(String(1024), nullable=True)
    duration_seconds: Mapped[int] = mapped_column(Integer, default=0)
    width: Mapped[int] = mapped_column(Integer, default=1920)
    height: Mapped[int] = mapped_column(Integer, default=1080)
    accessibility_status: Mapped[str] = mapped_column(String(64), default="OFFICIAL_METADATA_ONLY")
    storage_key: Mapped[str | None] = mapped_column(String(512), nullable=True)


class Transcript(Base):
    __tablename__ = "transcripts"
    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=new_id)
    project_id: Mapped[str] = mapped_column(ForeignKey("projects.id", ondelete="CASCADE"), index=True)
    start_ms: Mapped[int] = mapped_column(Integer, nullable=False)
    end_ms: Mapped[int] = mapped_column(Integer, nullable=False)
    speaker: Mapped[str] = mapped_column(String(64), default="Speaker 1")
    text: Mapped[str] = mapped_column(Text, nullable=False)
    confidence: Mapped[float] = mapped_column(Float, default=0.95)


class ClipCandidate(Base):
    __tablename__ = "clip_candidates"
    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=new_id)
    project_id: Mapped[str] = mapped_column(ForeignKey("projects.id", ondelete="CASCADE"), index=True)
    title: Mapped[str] = mapped_column(String(255), nullable=False)
    description: Mapped[str] = mapped_column(Text, default="")
    category: Mapped[str] = mapped_column(String(64), default="HOOK")
    start_ms: Mapped[int] = mapped_column(Integer, nullable=False)
    end_ms: Mapped[int] = mapped_column(Integer, nullable=False)
    duration_sec: Mapped[int] = mapped_column(Integer, nullable=False)
    transcript_snippet: Mapped[str] = mapped_column(Text, default="")
    score_overall: Mapped[int] = mapped_column(Integer, default=85)
    hook_strength: Mapped[int] = mapped_column(Integer, default=85)
    emotional_engagement: Mapped[int] = mapped_column(Integer, default=80)
    story_completeness: Mapped[int] = mapped_column(Integer, default=88)
    audio_engagement: Mapped[int] = mapped_column(Integer, default=82)
    visual_engagement: Mapped[int] = mapped_column(Integer, default=80)
    information_density: Mapped[int] = mapped_column(Integer, default=84)
    recommended_aspect: Mapped[str] = mapped_column(String(32), default="VERTICAL_9_16")
    suggested_caption_style: Mapped[str] = mapped_column(String(48), default="VIRAL_SHORTS")


class GeneratedClip(Base):
    __tablename__ = "generated_clips"
    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=new_id)
    project_id: Mapped[str] = mapped_column(ForeignKey("projects.id", ondelete="CASCADE"), index=True)
    candidate_id: Mapped[str | None] = mapped_column(String(64), nullable=True)
    title: Mapped[str] = mapped_column(String(255), nullable=False)
    description: Mapped[str] = mapped_column(Text, default="")
    aspect_ratio: Mapped[str] = mapped_column(String(32), default="VERTICAL_9_16")
    duration_sec: Mapped[int] = mapped_column(Integer, default=30)
    start_ms: Mapped[int] = mapped_column(Integer, default=0)
    end_ms: Mapped[int] = mapped_column(Integer, default=30000)
    score_overall: Mapped[int] = mapped_column(Integer, default=85)
    framing_mode: Mapped[str] = mapped_column(String(48), default="ACTIVE_SPEAKER")
    manual_crop_x: Mapped[float] = mapped_column(Float, default=0.5)
    manual_crop_y: Mapped[float] = mapped_column(Float, default=0.45)
    zoom_scale: Mapped[float] = mapped_column(Float, default=1.0)
    brightness: Mapped[float] = mapped_column(Float, default=0.0)
    contrast: Mapped[float] = mapped_column(Float, default=1.05)
    saturation: Mapped[float] = mapped_column(Float, default=1.08)
    sharpness: Mapped[float] = mapped_column(Float, default=0.25)
    subtitle_style: Mapped[str] = mapped_column(String(48), default="VIRAL_SHORTS")
    status: Mapped[str] = mapped_column(String(32), default="READY")
    storage_key: Mapped[str | None] = mapped_column(String(512), nullable=True)


class SubtitleTrack(Base):
    __tablename__ = "subtitle_tracks"
    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=new_id)
    clip_id: Mapped[str] = mapped_column(ForeignKey("generated_clips.id", ondelete="CASCADE"), index=True)
    language: Mapped[str] = mapped_column(String(48), default="English")
    srt_content: Mapped[str] = mapped_column(Text, default="")
    vtt_content: Mapped[str] = mapped_column(Text, default="")


class ProcessingJob(Base):
    __tablename__ = "processing_jobs"
    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=new_id)
    project_id: Mapped[str] = mapped_column(ForeignKey("projects.id", ondelete="CASCADE"), index=True)
    user_id: Mapped[str] = mapped_column(ForeignKey("users.id", ondelete="CASCADE"), index=True)
    job_type: Mapped[str] = mapped_column(String(48), default="ANALYZE")
    status: Mapped[str] = mapped_column(String(32), default="PENDING")
    progress: Mapped[float] = mapped_column(Float, default=0.0)
    message: Mapped[str] = mapped_column(String(255), default="")
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=utcnow)
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=utcnow, onupdate=utcnow)


class ExportJob(Base):
    __tablename__ = "export_jobs"
    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=new_id)
    clip_id: Mapped[str] = mapped_column(ForeignKey("generated_clips.id", ondelete="CASCADE"), index=True)
    user_id: Mapped[str] = mapped_column(ForeignKey("users.id", ondelete="CASCADE"), index=True)
    format: Mapped[str] = mapped_column(String(16), default="MP4")
    resolution: Mapped[str] = mapped_column(String(16), default="P1080")
    codec: Mapped[str] = mapped_column(String(16), default="H264")
    status: Mapped[str] = mapped_column(String(32), default="READY")
    signed_url: Mapped[str | None] = mapped_column(String(1024), nullable=True)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=utcnow)


class UserSettings(Base):
    __tablename__ = "user_settings"
    user_id: Mapped[str] = mapped_column(ForeignKey("users.id", ondelete="CASCADE"), primary_key=True)
    default_aspect_ratio: Mapped[str] = mapped_column(String(32), default="VERTICAL_9_16")
    default_quality_preset: Mapped[str] = mapped_column(String(32), default="STANDARD")
    notifications_enabled: Mapped[bool] = mapped_column(Boolean, default=True)


class UsageRecord(Base):
    __tablename__ = "usage_records"
    id: Mapped[str] = mapped_column(String(64), primary_key=True, default=new_id)
    user_id: Mapped[str] = mapped_column(ForeignKey("users.id", ondelete="CASCADE"), index=True)
    month_key: Mapped[str] = mapped_column(String(16), index=True)
    minutes_processed: Mapped[int] = mapped_column(Integer, default=0)
    exports_count: Mapped[int] = mapped_column(Integer, default=0)


class Subscription(Base):
    __tablename__ = "subscriptions"
    user_id: Mapped[str] = mapped_column(ForeignKey("users.id", ondelete="CASCADE"), primary_key=True)
    plan: Mapped[str] = mapped_column(String(24), default="FREE")
    status: Mapped[str] = mapped_column(String(24), default="ACTIVE")
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=utcnow, onupdate=utcnow)
