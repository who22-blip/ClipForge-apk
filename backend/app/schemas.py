from pydantic import BaseModel, EmailStr, Field


class AuthRequest(BaseModel):
    email: EmailStr
    password: str = Field(min_length=6, max_length=128)
    display_name: str | None = Field(default=None, max_length=120)


class AuthResponse(BaseModel):
    access_token: str
    token_type: str = "bearer"
    user_id: str
    email: str
    display_name: str
    plan: str


class ValidateSourceRequest(BaseModel):
    url: str = Field(min_length=5, max_length=1024)


class ValidateSourceResponse(BaseModel):
    valid: bool
    video_id: str | None = None
    normalized_url: str
    title: str | None = None
    channel_name: str | None = None
    thumbnail_url: str | None = None
    duration_seconds: int | None = None
    source_width: int | None = None
    source_height: int | None = None
    accessibility_status: str
    can_process_video_bytes: bool = False
    message: str


class CreateProjectRequest(BaseModel):
    title: str = Field(min_length=1, max_length=255)
    source_url: str = Field(min_length=5, max_length=1024)
    source_type: str = "YOUTUBE_OEMBED"
    target_duration_sec: int = Field(default=45, ge=10, le=180)
    aspect_ratio: str = "VERTICAL_9_16"
    framing_mode: str = "ACTIVE_SPEAKER"
    quality_preset: str = "STANDARD"
    subtitle_style: str = "VIRAL_SHORTS"
    subtitle_language: str = "English"


class AnalyzeProjectRequest(BaseModel):
    project_id: str
    transcript_override: str | None = None
    clip_count: int = Field(default=5, ge=1, le=15)
    target_duration_sec: int = Field(default=45, ge=10, le=180)


class GenerateClipsRequest(BaseModel):
    candidate_ids: list[str]
    aspect_ratio: str = "VERTICAL_9_16"
    framing_mode: str = "ACTIVE_SPEAKER"
    quality_preset: str = "STANDARD"
    subtitle_style: str = "VIRAL_SHORTS"


class ClipSettingsPatchRequest(BaseModel):
    start_ms: int | None = None
    end_ms: int | None = None
    framing_mode: str | None = None
    manual_crop_x: float | None = Field(default=None, ge=0.0, le=1.0)
    manual_crop_y: float | None = Field(default=None, ge=0.0, le=1.0)
    zoom_scale: float | None = Field(default=None, ge=1.0, le=3.0)
    brightness: float | None = Field(default=None, ge=-1.0, le=1.0)
    contrast: float | None = Field(default=None, ge=0.2, le=2.5)
    saturation: float | None = Field(default=None, ge=0.0, le=3.0)
    sharpness: float | None = Field(default=None, ge=0.0, le=2.0)
    subtitle_style: str | None = None
