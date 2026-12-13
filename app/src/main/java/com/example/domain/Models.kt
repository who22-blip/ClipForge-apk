package com.example.domain

enum class ThemePreference(val label: String) {
    DARK("Studio Dark"),
    LIGHT("Daylight"),
    SYSTEM("System")
}

enum class UserPlan(val label: String, val monthlyMinutesLimit: Int, val maxClipsPerVideo: Int) {
    FREE("Free", 30, 3),
    PRO("Pro Studio", 600, 15)
}

enum class SourceProviderType(val label: String, val subtitle: String) {
    YOUTUBE_OEMBED("YouTube Official Metadata", "Validates public YouTube metadata via official APIs without bypassing DRM"),
    LOCAL_AUTHORIZED_IMPORT("Authorized Device Video", "Import your own video via Android Photo Picker for full on-device ML Kit face tracking & MP4 export"),
    BACKEND_AUTHORIZED_PIPELINE("ClipForge Server Pipeline", "Connects to your FastAPI + Whisper + FFmpeg + OpenCV server for full cloud processing")
}

enum class ProjectStatus(val label: String, val isTerminal: Boolean = false) {
    CREATED("Created"),
    VALIDATING_SOURCE("Validating Source"),
    ANALYZING("Analyzing"),
    TRANSCRIBING("Transcribing"),
    DETECTING_MOMENTS("Detecting Moments"),
    GENERATING_CLIPS("Generating Clips"),
    ENHANCING("Enhancing"),
    RENDERING_SUBTITLES("Rendering Subtitles"),
    EXPORTING("Exporting"),
    COMPLETED("Completed", true),
    FAILED("Failed", true)
}

enum class AspectRatioOption(val label: String, val ratioFloat: Float, val widthRatio: Int, val heightRatio: Int) {
    VERTICAL_9_16("9:16", 9f / 16f, 9, 16),
    LANDSCAPE_16_9("16:9", 16f / 9f, 16, 9),
    SQUARE_1_1("1:1", 1f, 1, 1)
}

enum class DurationPreset(val label: String, val seconds: Int?) {
    SEC_15("15s", 15),
    SEC_30("30s", 30),
    SEC_45("45s", 45),
    SEC_60("60s", 60),
    SEC_90("90s", 90),
    SEC_120("120s", 120),
    CUSTOM("Custom", null)
}

enum class FramingMode(val label: String, val description: String, val isPro: Boolean = false) {
    ACTIVE_SPEAKER("Active Speaker", "Tracks the current speaking face and smoothly centers them in 9:16"),
    SINGLE_PERSON("Single Person", "Locks onto the primary subject without jumping to background faces"),
    TWO_PERSON_SPLIT("Two-Person Split", "Stacks two speakers cleanly in vertical top/bottom split canvas", isPro = true),
    GROUP_FRAMING("Group Framing", "Dynamic wide-to-medium crop keeping multiple guests visible", isPro = true),
    SMART_AUTO_CROP("Smart Auto Crop", "Combines face saliency and motion energy to keep action centered"),
    MANUAL_REFRAME("Manual Reframe", "Lock custom X/Y horizontal pan and zoom scale per clip")
}

enum class QualityPreset(val label: String, val isPro: Boolean = false) {
    STANDARD("Standard"),
    HIGH("High", isPro = true),
    ULTRA("Ultra", isPro = true)
}

enum class ResolutionOption(val label: String, val heightPx: Int, val isPro: Boolean = false) {
    P480("480p", 480),
    P720("720p", 720),
    P1080("1080p", 1080, isPro = true),
    P1440("1440p", 1440, isPro = true),
    P2160("4K", 2160, isPro = true)
}

enum class VideoCodecOption(val label: String, val isPro: Boolean = false) {
    H264("H.264 (MP4)"),
    H265("H.265 / HEVC", isPro = true)
}

enum class SubtitleStylePreset(
    val label: String,
    val description: String,
    val defaultFont: String,
    val defaultSizeSp: Int,
    val defaultColorHex: String,
    val defaultHighlightHex: String,
    val defaultBgOpacity: Float,
    val isPro: Boolean = false
) {
    VIRAL_SHORTS("Viral Shorts", "High-contrast bold pop words with active keyword highlight", "Space Grotesk", 22, "#FFFFFF", "#00E5C3", 0.0f),
    BOLD_CAPTIONS("Bold Captions", "Thick outline punchy 2-word chunks", "Plus Jakarta Sans", 21, "#FFF200", "#FF3D6E", 0.15f),
    PODCAST("Podcast", "Speaker-aware clean lower-third pills", "Plus Jakarta Sans", 17, "#F3F6FC", "#00E5C3", 0.65f),
    CINEMATIC("Cinematic", "Subtle film-grade bottom captions", "Plus Jakarta Sans", 15, "#EAECEF", "#FFB800", 0.35f, isPro = true),
    MINIMAL("Minimal", "Clean translucent backdrop with crisp tracking", "Plus Jakarta Sans", 16, "#FFFFFF", "#FFFFFF", 0.45f),
    EDUCATIONAL("Educational", "Structured top/bottom callouts with term highlights", "Space Grotesk", 18, "#FFFFFF", "#38BDF8", 0.72f, isPro = true),
    KARAOKE("Karaoke", "Word-by-word animated sweep highlight", "Space Grotesk", 21, "#D0D7E5", "#FF3D6E", 0.25f, isPro = true),
    HIGHLIGHTED_KEYWORDS("Highlighted Keywords", "Emphasizes key hooks and numbers automatically", "Space Grotesk", 20, "#FFFFFF", "#FFB800", 0.40f, isPro = true)
}

enum class ClipSortOption(val label: String) {
    MOST_INTERESTING("Most Interesting"),
    HIGHEST_HOOK("Highest Hook"),
    FUNNY("Funny"),
    EMOTIONAL("Emotional"),
    EDUCATIONAL("Educational"),
    SHORTEST("Shortest"),
    LONGEST("Longest")
}

enum class MomentCategory(val label: String) {
    HOOK("Strong Hook"),
    EDUCATIONAL("Educational"),
    FUNNY("Funny"),
    EMOTIONAL("Emotional Story"),
    CONTROVERSIAL("Debate / Hot Take"),
    MOTIVATIONAL("Motivational"),
    STORY("Complete Story")
}

data class FaceBoxNorm(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val trackingId: Int? = null,
    val timestampMs: Long = 0L
) {
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

data class AnalysisConfig(
    val targetDurationSec: Int = 45,
    val aspectRatio: AspectRatioOption = AspectRatioOption.VERTICAL_9_16,
    val framingMode: FramingMode = FramingMode.ACTIVE_SPEAKER,
    val qualityPreset: QualityPreset = QualityPreset.STANDARD,
    val subtitleStyle: SubtitleStylePreset = SubtitleStylePreset.VIRAL_SHORTS,
    val subtitleLanguage: String = "English",
    val clipCount: Int = 5,
    val avoidMidSentenceCuts: Boolean = true,
    val removeDeadAir: Boolean = true
)

data class YouTubeValidationResult(
    val isValid: Boolean,
    val normalizedUrl: String,
    val videoId: String?,
    val isLiveUrl: Boolean,
    val title: String?,
    val channelName: String?,
    val thumbnailUrl: String?,
    val width: Int?,
    val height: Int?,
    val durationEstimateSec: Int?,
    val accessibilityStatus: String,
    val canDirectDownloadBytes: Boolean,
    val legalNotice: String,
    val errorMessage: String? = null
)

fun formatTimestampMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}

fun formatSrtTimestamp(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val hours = clamped / 3_600_000L
    val mins = (clamped % 3_600_000L) / 60_000L
    val secs = (clamped % 60_000L) / 1000L
    val millis = clamped % 1000L
    return "%02d:%02d:%02d,%03d".format(hours, mins, secs, millis)
}

fun formatVttTimestamp(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val hours = clamped / 3_600_000L
    val mins = (clamped % 3_600_000L) / 60_000L
    val secs = (clamped % 60_000L) / 1000L
    val millis = clamped % 1000L
    return "%02d:%02d:%02d.%03d".format(hours, mins, secs, millis)
}
