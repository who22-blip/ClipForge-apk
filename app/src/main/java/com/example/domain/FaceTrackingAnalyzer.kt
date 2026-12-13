package com.example.domain

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

data class LocalVideoMetadata(
    val durationSec: Int,
    val width: Int,
    val height: Int,
    val displayTitle: String
)

data class FaceScanResult(
    val faces: List<FaceBoxNorm>,
    val suggestedCropX: Float,
    val suggestedCropY: Float,
    val suggestedZoom: Float,
    val summary: String
)

class FaceTrackingAnalyzer(private val context: Context) {

    private val detectorOptions = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .enableTracking()
        .build()

    suspend fun inspectLocalVideo(uri: Uri): LocalVideoMetadata = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 60_000L
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 1920
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 1080
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
                ?: "Imported Studio Video"
            LocalVideoMetadata(
                durationSec = (durationMs / 1000L).toInt().coerceAtLeast(5),
                width = width,
                height = height,
                displayTitle = title
            )
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun analyzeFacesInClip(
        videoUri: Uri?,
        startMs: Long,
        endMs: Long,
        framingMode: FramingMode
    ): FaceScanResult = withContext(Dispatchers.Default) {
        if (videoUri == null) {
            return@withContext FaceScanResult(
                faces = emptyList(),
                suggestedCropX = 0.5f,
                suggestedCropY = 0.42f,
                suggestedZoom = 1.0f,
                summary = "No local video bytes attached — attach a video via Photo Picker or connect backend for frame-level ML Kit face tracking."
            )
        }

        val retriever = MediaMetadataRetriever()
        val detector = FaceDetection.getClient(detectorOptions)
        val detectedBoxes = mutableListOf<FaceBoxNorm>()
        try {
            retriever.setDataSource(context, videoUri)
            val durationMs = (endMs - startMs).coerceAtLeast(3_000L)
            val samplePoints = listOf(
                startMs + durationMs / 5,
                startMs + durationMs / 2,
                startMs + (durationMs * 4) / 5
            )
            for (pointMs in samplePoints) {
                val frame = retriever.getFrameAtTime(
                    pointMs * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                ) ?: continue
                val fw = frame.width.coerceAtLeast(1).toFloat()
                val fh = frame.height.coerceAtLeast(1).toFloat()
                val input = InputImage.fromBitmap(frame, 0)
                val faces = suspendCancellableCoroutine { cont ->
                    detector.process(input)
                        .addOnSuccessListener { result ->
                            if (cont.isActive) cont.resume(result)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                }
                faces.forEach { face ->
                    val b = face.boundingBox
                    detectedBoxes.add(
                        FaceBoxNorm(
                            left = (b.left / fw).coerceIn(0f, 1f),
                            top = (b.top / fh).coerceIn(0f, 1f),
                            right = (b.right / fw).coerceIn(0f, 1f),
                            bottom = (b.bottom / fh).coerceIn(0f, 1f),
                            trackingId = face.trackingId,
                            timestampMs = pointMs
                        )
                    )
                }
                frame.recycle()
            }
        } catch (e: Exception) {
            return@withContext FaceScanResult(
                faces = emptyList(),
                suggestedCropX = 0.5f,
                suggestedCropY = 0.45f,
                suggestedZoom = 1.0f,
                summary = "Face scan skipped (${e.localizedMessage ?: "unsupported stream"})."
            )
        } finally {
            runCatching { detector.close() }
            runCatching { retriever.release() }
        }

        if (detectedBoxes.isEmpty()) {
            return@withContext FaceScanResult(
                faces = emptyList(),
                suggestedCropX = 0.5f,
                suggestedCropY = 0.45f,
                suggestedZoom = 1.0f,
                summary = "ML Kit scanned 3 keyframes: 0 faces detected, using Smart Center framing."
            )
        }

        val distinctSpeakers = detectedBoxes.mapNotNull { it.trackingId }.distinct().size.coerceAtLeast(1)
        val avgX = detectedBoxes.map { it.centerX }.average().toFloat().coerceIn(0.15f, 0.85f)
        val avgY = detectedBoxes.map { it.centerY }.average().toFloat().coerceIn(0.20f, 0.80f)
        val avgFaceHeight = detectedBoxes.map { it.bottom - it.top }.average().toFloat()
        val zoom = when {
            framingMode == FramingMode.GROUP_FRAMING && distinctSpeakers > 1 -> 1.0f
            avgFaceHeight < 0.22f -> 1.25f
            else -> 1.08f
        }

        FaceScanResult(
            faces = detectedBoxes,
            suggestedCropX = avgX,
            suggestedCropY = avgY,
            suggestedZoom = zoom,
            summary = "ML Kit detected $distinctSpeakers active subject(s) across ${detectedBoxes.size} face samples — 9:16 crop locked at X=${(avgX * 100).toInt()}%."
        )
    }
}
