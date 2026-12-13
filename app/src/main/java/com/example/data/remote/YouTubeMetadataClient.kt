package com.example.data.remote

import com.example.domain.YouTubeValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class YouTubeMetadataClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun parseVideoId(rawUrl: String): Pair<String?, Boolean> {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null to false
        val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val uri = runCatching { URI.create(normalized) }.getOrNull() ?: return null to false
        val host = uri.host?.lowercase().orEmpty()
        val isYouTubeHost = host == "youtu.be" ||
            host == "youtube.com" ||
            host == "www.youtube.com" ||
            host == "m.youtube.com" ||
            host == "music.youtube.com"
        if (!isYouTubeHost) return null to false

        val segments = uri.rawPath.orEmpty().split('/').filter { it.isNotBlank() }
        if (host == "youtu.be") {
            val id = segments.firstOrNull()?.takeIf { isValidVideoId(it) }
            return id to false
        }

        val isLive = segments.firstOrNull() == "live"
        val queryV = parseQueryParam(uri.rawQuery, "v")
        val videoId = when {
            segments.firstOrNull() == "watch" || uri.rawPath == "/watch" -> queryV
            segments.size >= 2 && segments[0] in listOf("live", "shorts", "embed", "v") -> segments[1]
            else -> queryV
        }?.takeIf { isValidVideoId(it) }

        return videoId to isLive
    }

    private fun parseQueryParam(rawQuery: String?, key: String): String? {
        if (rawQuery.isNullOrBlank()) return null
        return rawQuery.split('&')
            .mapNotNull { pair ->
                val parts = pair.split('=', limit = 2)
                if (parts.size == 2 && parts[0] == key) {
                    URLDecoder.decode(parts[1], "UTF-8")
                } else null
            }
            .firstOrNull()
    }

    private fun isValidVideoId(candidate: String): Boolean {
        return candidate.length == 11 && candidate.all { it.isLetterOrDigit() || it == '-' || it == '_' }
    }

    suspend fun validateAndFetchMetadata(rawUrl: String): YouTubeValidationResult = withContext(Dispatchers.IO) {
        val (videoId, isLive) = parseVideoId(rawUrl)
        if (videoId == null) {
            return@withContext YouTubeValidationResult(
                isValid = false,
                normalizedUrl = rawUrl.trim(),
                videoId = null,
                isLiveUrl = false,
                title = null,
                channelName = null,
                thumbnailUrl = null,
                width = null,
                height = null,
                durationEstimateSec = null,
                accessibilityStatus = "INVALID_URL",
                canDirectDownloadBytes = false,
                legalNotice = "Enter a valid youtube.com/watch?v=..., youtu.be/..., or youtube.com/live/... URL.",
                errorMessage = "Unrecognized YouTube URL format. Supported formats include watch?v=, youtu.be/, live/, and shorts/."
            )
        }

        val canonicalUrl = "https://www.youtube.com/watch?v=$videoId"
        val fallbackThumb = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
        val encoded = URLEncoder.encode(canonicalUrl, "UTF-8")
        val oEmbedUrl = "https://www.youtube.com/oembed?url=$encoded&format=json"

        return@withContext try {
            val request = Request.Builder()
                .url(oEmbedUrl)
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val reason = when (response.code) {
                        401, 403 -> "Embedding or metadata access is restricted by the video owner (HTTP ${response.code})."
                        404 -> "Video not found or private (HTTP 404)."
                        else -> "YouTube metadata lookup returned HTTP ${response.code}."
                    }
                    YouTubeValidationResult(
                        isValid = true,
                        normalizedUrl = canonicalUrl,
                        videoId = videoId,
                        isLiveUrl = isLive,
                        title = null,
                        channelName = null,
                        thumbnailUrl = fallbackThumb,
                        width = null,
                        height = null,
                        durationEstimateSec = null,
                        accessibilityStatus = "RESTRICTED_OR_PRIVATE",
                        canDirectDownloadBytes = false,
                        legalNotice = "$reason ClipForge never bypasses YouTube DRM or access restrictions. Import an authorized local video file or connect your ClipForge server for authorized source processing.",
                        errorMessage = reason
                    )
                } else {
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val title = json.optString("title").ifBlank { "YouTube Video ($videoId)" }
                    val author = json.optString("author_name").ifBlank { "YouTube Creator" }
                    val thumb = json.optString("thumbnail_url").ifBlank { fallbackThumb }
                    val width = json.optInt("width", 1280).takeIf { it > 0 } ?: 1280
                    val height = json.optInt("height", 720).takeIf { it > 0 } ?: 720

                    YouTubeValidationResult(
                        isValid = true,
                        normalizedUrl = canonicalUrl,
                        videoId = videoId,
                        isLiveUrl = isLive,
                        title = title,
                        channelName = author,
                        thumbnailUrl = thumb,
                        width = width,
                        height = height,
                        durationEstimateSec = null,
                        accessibilityStatus = if (isLive) "LIVE_METADATA_VERIFIED" else "OFFICIAL_METADATA_VERIFIED",
                        canDirectDownloadBytes = false,
                        legalNotice = "Official metadata retrieved via YouTube oEmbed. Standard YouTube URLs do not expose raw downloadable video bytes on-device. Attach an authorized video file via Photo Picker for real on-device ML Kit face tracking & MP4 rendering, or route through your authorized ClipForge backend.",
                        errorMessage = null
                    )
                }
            }
        } catch (e: Exception) {
            YouTubeValidationResult(
                isValid = true,
                normalizedUrl = canonicalUrl,
                videoId = videoId,
                isLiveUrl = isLive,
                title = "YouTube Video ($videoId)",
                channelName = "Offline Metadata Pending",
                thumbnailUrl = fallbackThumb,
                width = 1280,
                height = 720,
                durationEstimateSec = null,
                accessibilityStatus = "NETWORK_UNAVAILABLE",
                canDirectDownloadBytes = false,
                legalNotice = "Could not reach YouTube oEmbed (${e.localizedMessage ?: "offline"}). You can still import a local authorized video via Photo Picker.",
                errorMessage = e.localizedMessage ?: "Network error while fetching YouTube metadata"
            )
        }
    }
}
