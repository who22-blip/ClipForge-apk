import os
import re
import subprocess
from urllib.parse import parse_qs, quote, urlparse
import httpx

YOUTUBE_ID_RE = re.compile(r"^[a-zA-Z0-9_-]{11}$")


def parse_youtube_url(raw_url: str) -> tuple[str | None, bool]:
    parsed = urlparse(raw_url.strip())
    host = (parsed.hostname or "").lower()
    if host not in {"youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be", "music.youtube.com"}:
        return None, False

    if host == "youtu.be":
        vid = parsed.path.strip("/").split("/")[0]
        return (vid if YOUTUBE_ID_RE.match(vid) else None), False

    parts = [p for p in parsed.path.split("/") if p]
    is_live = len(parts) >= 1 and parts[0] == "live"
    vid = None
    if parsed.path == "/watch" or (parts and parts[0] == "watch"):
        vid = parse_qs(parsed.query).get("v", [None])[0]
    elif len(parts) >= 2 and parts[0] in {"live", "shorts", "embed", "v"}:
        vid = parts[1]
    return (vid if vid and YOUTUBE_ID_RE.match(vid) else None), is_live


async def fetch_youtube_metadata(url: str) -> dict:
    video_id, is_live = parse_youtube_url(url)
    if not video_id:
        return {
            "valid": False,
            "video_id": None,
            "normalized_url": url,
            "accessibility_status": "INVALID_URL",
            "can_process_video_bytes": False,
            "message": "Invalid YouTube URL format.",
        }

    canonical = f"https://www.youtube.com/watch?v={video_id}"
    oembed = f"https://www.youtube.com/oembed?url={quote(canonical, safe='')}&format=json"
    async with httpx.AsyncClient(timeout=8.0) as client:
        resp = await client.get(oembed)
        if resp.status_code != 200:
            return {
                "valid": True,
                "video_id": video_id,
                "normalized_url": canonical,
                "thumbnail_url": f"https://i.ytimg.com/vi/{video_id}/hqdefault.jpg",
                "accessibility_status": "RESTRICTED_OR_PRIVATE",
                "can_process_video_bytes": False,
                "message": f"Metadata restricted (HTTP {resp.status_code}). Provide authorized source media to render.",
            }
        data = resp.json()
        return {
            "valid": True,
            "video_id": video_id,
            "normalized_url": canonical,
            "title": data.get("title"),
            "channel_name": data.get("author_name"),
            "thumbnail_url": data.get("thumbnail_url"),
            "source_width": data.get("width", 1280),
            "source_height": data.get("height", 720),
            "accessibility_status": "LIVE_METADATA_VERIFIED" if is_live else "OFFICIAL_METADATA_VERIFIED",
            "can_process_video_bytes": False,
            "message": "Official YouTube metadata verified. Upload/attach authorized source media for FFmpeg rendering.",
        }


def build_ffmpeg_reframe_command(
    input_path: str,
    output_path: str,
    start_sec: float,
    duration_sec: float,
    crop_x_norm: float,
    aspect_ratio: str,
    brightness: float,
    contrast: float,
    saturation: float,
    srt_path: str | None = None,
    codec: str = "H264",
) -> list[str]:
    """Builds a real FFmpeg command performing 9:16/16:9/1:1 full-canvas reframing, color grading, and subtitle burn-in."""
    if aspect_ratio == "VERTICAL_9_16":
        crop_expr = f"crop=ih*9/16:ih:(iw-ih*9/16)*{crop_x_norm:.3f}:0,scale=1080:1920:flags=lanczos"
    elif aspect_ratio == "SQUARE_1_1":
        crop_expr = f"crop=ih:ih:(iw-ih)*{crop_x_norm:.3f}:0,scale=1080:1080:flags=lanczos"
    else:
        crop_expr = "scale=1920:1080:flags=lanczos"

    eq_filter = f"eq=brightness={brightness:.2f}:contrast={contrast:.2f}:saturation={saturation:.2f}"
    vf_chain = [crop_expr, eq_filter]
    if srt_path and os.path.exists(srt_path):
        escaped = srt_path.replace(":", "\\:")
        vf_chain.append(f"subtitles='{escaped}'")

    vcodec = "libx265" if codec.upper() == "H265" else "libx264"
    return [
        "ffmpeg", "-y",
        "-ss", f"{start_sec:.2f}",
        "-t", f"{duration_sec:.2f}",
        "-i", input_path,
        "-vf", ",".join(vf_chain),
        "-af", "loudnorm=I=-14:TP=-1.5:LRA=11",
        "-c:v", vcodec,
        "-preset", "medium",
        "-crf", "20",
        "-c:a", "aac",
        "-b:a", "192k",
        "-movflags", "+faststart",
        output_path,
    ]


def execute_ffmpeg(cmd: list[str]) -> tuple[bool, str]:
    try:
        proc = subprocess.run(cmd, capture_output=True, text=True, timeout=300)
        return proc.returncode == 0, proc.stderr[-500:]
    except Exception as exc:
        return False, str(exc)
