package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AuthRequest(
    val email: String,
    val password: String,
    val display_name: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthResponse(
    val access_token: String,
    val token_type: String = "bearer",
    val user_id: String,
    val email: String,
    val display_name: String,
    val plan: String = "FREE"
)

@JsonClass(generateAdapter = true)
data class ValidateSourceRequest(
    val url: String
)

@JsonClass(generateAdapter = true)
data class ValidateSourceResponse(
    val valid: Boolean,
    val video_id: String? = null,
    val normalized_url: String,
    val title: String? = null,
    val channel_name: String? = null,
    val thumbnail_url: String? = null,
    val duration_seconds: Int? = null,
    val source_width: Int? = null,
    val source_height: Int? = null,
    val accessibility_status: String = "OFFICIAL_METADATA_ONLY",
    val can_process_video_bytes: Boolean = false,
    val message: String
)

@JsonClass(generateAdapter = true)
data class CreateProjectRequest(
    val title: String,
    val source_url: String,
    val source_type: String,
    val target_duration_sec: Int = 45,
    val aspect_ratio: String = "VERTICAL_9_16",
    val framing_mode: String = "ACTIVE_SPEAKER",
    val quality_preset: String = "STANDARD",
    val subtitle_style: String = "VIRAL_SHORTS",
    val subtitle_language: String = "English"
)

@JsonClass(generateAdapter = true)
data class AnalyzeProjectRequest(
    val project_id: String,
    val transcript_override: String? = null,
    val clip_count: Int = 5,
    val target_duration_sec: Int = 45
)

@JsonClass(generateAdapter = true)
data class RemoteProjectDto(
    val id: String,
    val user_id: String,
    val title: String,
    val source_url: String,
    val youtube_video_id: String? = null,
    val channel_name: String = "",
    val thumbnail_url: String? = null,
    val duration_seconds: Int = 0,
    val status: String = "CREATED",
    val progress: Float = 0f,
    val status_message: String = ""
)

@JsonClass(generateAdapter = true)
data class RemoteCandidateDto(
    val id: String,
    val title: String,
    val description: String,
    val category: String,
    val start_ms: Long,
    val end_ms: Long,
    val duration_sec: Int,
    val transcript_snippet: String,
    val score_overall: Int,
    val hook_strength: Int,
    val emotional_engagement: Int,
    val story_completeness: Int,
    val audio_engagement: Int,
    val visual_engagement: Int,
    val information_density: Int,
    val recommended_aspect: String = "VERTICAL_9_16",
    val suggested_caption_style: String = "VIRAL_SHORTS"
)

@JsonClass(generateAdapter = true)
data class RemoteTranscriptSegmentDto(
    val id: String,
    val start_ms: Long,
    val end_ms: Long,
    val speaker: String,
    val text: String,
    val confidence: Float = 0.95f
)

@JsonClass(generateAdapter = true)
data class AnalyzeProjectResponse(
    val project_id: String,
    val job_id: String,
    val status: String,
    val transcript: List<RemoteTranscriptSegmentDto> = emptyList(),
    val candidates: List<RemoteCandidateDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GenerateClipsRequest(
    val candidate_ids: List<String>,
    val aspect_ratio: String,
    val framing_mode: String,
    val quality_preset: String,
    val subtitle_style: String
)

@JsonClass(generateAdapter = true)
data class RemoteClipDto(
    val id: String,
    val project_id: String,
    val title: String,
    val description: String,
    val aspect_ratio: String,
    val duration_sec: Int,
    val start_ms: Long,
    val end_ms: Long,
    val score_overall: Int,
    val download_url: String? = null,
    val srt_url: String? = null,
    val vtt_url: String? = null,
    val status: String = "READY"
)

@JsonClass(generateAdapter = true)
data class JobStatusDto(
    val job_id: String,
    val project_id: String,
    val status: String,
    val progress: Float,
    val message: String
)

@JsonClass(generateAdapter = true)
data class ClipSettingsPatchRequest(
    val start_ms: Long? = null,
    val end_ms: Long? = null,
    val framing_mode: String? = null,
    val manual_crop_x: Float? = null,
    val manual_crop_y: Float? = null,
    val zoom_scale: Float? = null,
    val brightness: Float? = null,
    val contrast: Float? = null,
    val saturation: Float? = null,
    val sharpness: Float? = null,
    val subtitle_style: String? = null
)

@JsonClass(generateAdapter = true)
data class HealthResponse(
    val status: String,
    val service: String = "ClipForge API",
    val version: String = "1.0.0"
)
