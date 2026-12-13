# ClipForge — Full-Stack Android AI YouTube Shorts Studio

ClipForge is a full-stack Android application (Kotlin + Jetpack Compose + Material 3) paired with a Python FastAPI + PostgreSQL + Redis/Celery + FFmpeg backend for transforming long-form YouTube videos and authorized video sources into vertical short-form clips.

---

## Architecture Overview

### Android Application (`/app`)
- **UI & Theme**: Jetpack Compose, Material Design 3, adaptive `NavigationBar` (phones) / `NavigationRail` (tablets/foldables), Luxury Dark & Daylight themes with bundled `Space Grotesk`, `Plus Jakarta Sans`, and `JetBrains Mono` typography.
- **20 Screens**: Splash, Onboarding, Login/Register, Home Dashboard, YouTube URL Input, Source Preview, Processing Configuration, AI Analysis Progress, Interesting Moments Results, Clip Generation Results, Video Preview, Advanced Video Editor, Face Tracking Settings, Quality Enhancement Settings, Subtitle Editor, Export Screen, Project History, Settings, Subscription Plans, and Processing Notifications.
- **Persistence**: Room (`ClipForgeDatabase`) for projects, transcripts, candidates, generated clips, subtitle cues, processing jobs, and export history; DataStore (`PreferencesStore`) for user session, theme, backend endpoint, and plan limits.
- **YouTube Source Validation**: `YouTubeMetadataClient` validates `youtube.com/watch?v=`, `youtu.be/`, `youtube.com/live/`, and `youtube.com/shorts/` URLs and fetches official metadata from YouTube oEmbed without bypassing DRM or download restrictions.
- **On-Device Media & ML**:
  - Zero-permission Android Photo Picker (`PickVisualMedia.VideoOnly`) for authorized local video import.
  - **ML Kit Face Detection** (`FaceTrackingAnalyzer`) for speaker face detection & 9:16 crop center calculation.
  - **Media3 ExoPlayer** (`ClipPreviewStage`) for video playback + `ColorMatrix` enhancement preview + live styled subtitles.
  - **MediaExtractor + MediaMuxer** (`VideoExportEngine`) for trimming real MP4 clips, generating `.srt` / `.vtt` subtitles, bundling `.zip` batches, saving to `MediaStore`, and sharing via Android Share Sheet.
  - **WorkManager** (`ClipJobWorker`) for persistent background jobs and completion notifications.
- **AI Abstraction (`ClipAiRepository`)**: Routes AI transcript/moment analysis and caption translation through a single repository interface (`HybridClipAiRepository`), calling the FastAPI backend when connected or returning clearly labeled sample AI output when Firebase AI Logic / backend AI is not connected.

### Backend Server (`/backend`)
- **Stack**: Python 3.11, FastAPI, SQLAlchemy 2.0, PostgreSQL, Alembic, Redis, Celery, FFmpeg, `faster-whisper`, OpenCV, PySceneDetect, `slowapi` rate limiting, JWT auth.
- **Database Models**: `User`, `Project`, `SourceVideo`, `Transcript`, `ClipCandidate`, `GeneratedClip`, `SubtitleTrack`, `ProcessingJob`, `ExportJob`, `UserSettings`, `UsageRecord`, `Subscription`.

---

## Setup & Build Instructions

### 1. Android App
Open the project root in Android Studio or build via Gradle:
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

### 1b. Automatic Debug APK Builds & GitHub Releases (CI/CD)
This repository includes `.github/workflows/android-debug-apk.yml`, which automatically runs on every push to `main`/`master`, every `v*` tag push, pull requests, and manual **Run workflow** triggers:
- Provisioning `debug.keystore` cleanly in CI (from `debug.keystore.base64` or `keytool`), running JVM unit tests, and compiling `:app:assembleDebug`.
- Uploading **`ClipForge-debug.apk`** and **`SHA256SUMS.txt`** as downloadable **GitHub Actions Artifacts** on every run.
- Publishing **`ClipForge-debug.apk`** directly to **GitHub Releases** (under the `debug-latest` release on branch pushes, or the matching `v*` release on version tags) for one-click direct APK download:
  - Direct latest APK download: `https://github.com/who22-blip/ClipForge-/releases/latest/download/ClipForge-debug.apk`
  - Releases page: `https://github.com/who22-blip/ClipForge-/releases`
  - GitHub Actions builds: `https://github.com/who22-blip/ClipForge-/actions`

### 2. Backend Server (Docker Compose)
```bash
cd backend
cp .env.example .env
# Edit .env with your SECRET_KEY, DATABASE_URL, YOUTUBE_DATA_API_KEY, and AI provider key
docker compose up --build
```

### 3. Backend Local Development & Migrations
```bash
cd backend
python3 -m venv .venv && source .venv/bin/activate
pip install -r requirements.txt
alembic upgrade head
uvicorn app.main:app --reload --host 0.0.0.0 --port 8000
```
In the Android app's **Settings -> FastAPI Backend Connection**, enter `http://10.0.2.2:8000` (Android Emulator) or your server's HTTPS URL and tap **Test Backend Health**.

### 4. Backend Tests
```bash
cd backend
pytest
```

---

## REST API Endpoints

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/health` | Service health check |
| `POST` | `/api/auth/register` | Register account & issue JWT |
| `POST` | `/api/auth/login` | Authenticate & issue JWT |
| `POST` | `/api/projects/validate-source` | Validate YouTube URL & fetch official oEmbed metadata |
| `POST` | `/api/projects` | Create project |
| `GET` | `/api/projects` | List authenticated user's projects |
| `GET` | `/api/projects/{project_id}` | Get project details |
| `POST` | `/api/projects/analyze` | Run AI transcript & moment detection |
| `GET` | `/api/projects/{project_id}/transcript` | Fetch project transcript segments |
| `GET` | `/api/projects/{project_id}/clips` | Fetch generated clips |
| `POST` | `/api/projects/{project_id}/generate-clips` | Batch generate clips (plan-gated) |
| `PATCH` | `/api/clips/{clip_id}/settings` | Update trim, crop, enhancement, or subtitle settings |
| `POST` | `/api/clips/{clip_id}/render` | Queue FFmpeg render job |
| `POST` | `/api/clips/{clip_id}/enhance` | Queue quality enhancement job |
| `POST` | `/api/clips/{clip_id}/subtitles` | Queue subtitle burn-in job |
| `POST` | `/api/clips/{clip_id}/export` | Queue export job |
| `GET` | `/api/jobs/{job_id}` | Poll background processing job status |
| `DELETE` | `/api/projects/{project_id}` | Delete project |
