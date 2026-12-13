package com.example.domain

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.local.GeneratedClipEntity
import com.example.data.local.SubtitleCueEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportOutcome(
    val uri: Uri,
    val fileName: String,
    val format: String,
    val sizeBytes: Long,
    val savedToDeviceGallery: Boolean,
    val note: String
)

class VideoExportEngine(private val context: Context) {

    fun buildSrtContent(cues: List<SubtitleCueEntity>, clipStartOffsetMs: Long = 0L): String {
        val sb = StringBuilder()
        cues.forEachIndexed { index, cue ->
            val start = (cue.startMs - clipStartOffsetMs).coerceAtLeast(0L)
            val end = (cue.endMs - clipStartOffsetMs).coerceAtLeast(start + 500L)
            sb.append(index + 1).append('\n')
            sb.append(formatSrtTimestamp(start)).append(" --> ").append(formatSrtTimestamp(end)).append('\n')
            sb.append(cue.text.trim()).append("\n\n")
        }
        return sb.toString()
    }

    fun buildVttContent(cues: List<SubtitleCueEntity>, clipStartOffsetMs: Long = 0L): String {
        val sb = StringBuilder("WEBVTT\n\n")
        cues.forEachIndexed { index, cue ->
            val start = (cue.startMs - clipStartOffsetMs).coerceAtLeast(0L)
            val end = (cue.endMs - clipStartOffsetMs).coerceAtLeast(start + 500L)
            sb.append(index + 1).append('\n')
            sb.append(formatVttTimestamp(start)).append(" --> ").append(formatVttTimestamp(end)).append('\n')
            sb.append(cue.text.trim()).append("\n\n")
        }
        return sb.toString()
    }

    suspend fun exportSubtitleFile(
        clip: GeneratedClipEntity,
        cues: List<SubtitleCueEntity>,
        format: String // "SRT" or "VTT"
    ): ExportOutcome = withContext(Dispatchers.IO) {
        val ext = if (format.equals("VTT", ignoreCase = true)) "vtt" else "srt"
        val safeTitle = sanitizeFileName(clip.title)
        val fileName = "${safeTitle}_${clip.id.take(6)}.$ext"
        val content = if (ext == "vtt") buildVttContent(cues, clip.startMs) else buildSrtContent(cues, clip.startMs)
        val bytes = content.toByteArray(Charsets.UTF_8)

        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val localFile = File(exportsDir, fileName)
        localFile.writeBytes(bytes)

        val savedUri = saveDocumentToMediaStore(fileName, if (ext == "vtt") "text/vtt" else "application/x-subrip", bytes)
        val shareUri = savedUri ?: FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", localFile)

        ExportOutcome(
            uri = shareUri,
            fileName = fileName,
            format = ext.uppercase(),
            sizeBytes = bytes.size.toLong(),
            savedToDeviceGallery = savedUri != null,
            note = "Exported synchronized $ext subtitles (${cues.size} cues)."
        )
    }

    suspend fun exportTrimmedMp4Clip(
        clip: GeneratedClipEntity
    ): Result<ExportOutcome> = withContext(Dispatchers.IO) {
        val sourceUriStr = clip.sourceVideoUri
            ?: return@withContext Result.failure(
                IllegalStateException("No local video file attached. Import an authorized video via Photo Picker or run export on your ClipForge backend server.")
            )
        val sourceUri = Uri.parse(sourceUriStr)
        val safeTitle = sanitizeFileName(clip.title)
        val fileName = "${safeTitle}_${clip.aspectRatio}_${clip.resolution}.mp4"
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val outFile = File(exportsDir, fileName)

        try {
            trimMp4WithMediaMuxer(
                sourceUri = sourceUri,
                outputFile = outFile,
                startMs = clip.startMs,
                endMs = clip.endMs
            )
            val galleryUri = saveVideoToMediaStore(fileName, outFile)
            val finalUri = galleryUri ?: FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
            Result.success(
                ExportOutcome(
                    uri = finalUri,
                    fileName = fileName,
                    format = "MP4",
                    sizeBytes = outFile.length(),
                    savedToDeviceGallery = galleryUri != null,
                    note = "Trimmed and muxed real MP4 clip (${clip.durationSec}s) saved to ${if (galleryUri != null) "Movies/ClipForge" else "app exports"}."
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportBatchZip(
        clips: List<GeneratedClipEntity>,
        cuesByClip: Map<String, List<SubtitleCueEntity>>
    ): Result<ExportOutcome> = withContext(Dispatchers.IO) {
        if (clips.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Select at least one clip to export as ZIP."))
        }
        val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
        val fileName = "ClipForge_Batch_${System.currentTimeMillis() / 1000}.zip"
        val zipFile = File(exportsDir, fileName)

        try {
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                clips.forEach { clip ->
                    val cues = cuesByClip[clip.id].orEmpty()
                    val safeName = sanitizeFileName(clip.title)
                    // Include SRT + VTT + JSON metadata manifest for each clip
                    zos.putNextEntry(ZipEntry("${safeName}.srt"))
                    zos.write(buildSrtContent(cues, clip.startMs).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    zos.putNextEntry(ZipEntry("${safeName}.vtt"))
                    zos.write(buildVttContent(cues, clip.startMs).toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    // If an exported MP4 file exists locally, bundle it too
                    val localMp4 = File(exportsDir, "${safeName}_${clip.aspectRatio}_${clip.resolution}.mp4")
                    if (localMp4.exists()) {
                        zos.putNextEntry(ZipEntry(localMp4.name))
                        FileInputStream(localMp4).use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            val bytes = zipFile.readBytes()
            val savedUri = saveDocumentToMediaStore(fileName, "application/zip", bytes)
            val finalUri = savedUri ?: FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", zipFile)
            Result.success(
                ExportOutcome(
                    uri = finalUri,
                    fileName = fileName,
                    format = "ZIP",
                    sizeBytes = zipFile.length(),
                    savedToDeviceGallery = savedUri != null,
                    note = "Bundled ${clips.size} clip packages (SRT, VTT & available MP4s) into ZIP."
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun buildShareIntent(uri: Uri, mimeType: String, title: String): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Share $title")
    }

    private fun trimMp4WithMediaMuxer(
        sourceUri: Uri,
        outputFile: File,
        startMs: Long,
        endMs: Long
    ) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, sourceUri, null)
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val trackIndexMap = mutableMapOf<Int, Int>()
            var maxBufferSize = 1024 * 1024

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    val dstIndex = muxer.addTrack(format)
                    trackIndexMap[i] = dstIndex
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        maxBufferSize = maxOf(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                    }
                }
            }

            require(trackIndexMap.isNotEmpty()) { "Source file contains no compatible video or audio tracks." }

            val startUs = (startMs.coerceAtLeast(0L)) * 1000L
            val endUs = (endMs.coerceAtLeast(startMs + 1000L)) * 1000L
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            muxer.start()

            while (true) {
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)
                if (bufferInfo.size < 0) break

                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs > endUs) break

                if (sampleTimeUs >= startUs) {
                    bufferInfo.presentationTimeUs = (sampleTimeUs - startUs).coerceAtLeast(0L)
                    bufferInfo.flags = extractor.sampleFlags
                    val trackIdx = extractor.sampleTrackIndex
                    val dstIdx = trackIndexMap[trackIdx]
                    if (dstIdx != null) {
                        muxer.writeSampleData(dstIdx, buffer, bufferInfo)
                    }
                }
                extractor.advance()
            }
            muxer.stop()
        } finally {
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun saveVideoToMediaStore(fileName: String, sourceFile: File): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/ClipForge")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        }.getOrNull()
    }

    private fun saveDocumentToMediaStore(fileName: String, mimeType: String, bytes: ByteArray): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Files.FileColumns.DISPLAY_NAME, fileName)
                put(MediaStore.Files.FileColumns.MIME_TYPE, mimeType)
                put(MediaStore.Files.FileColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOCUMENTS}/ClipForge")
                put(MediaStore.Files.FileColumns.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values) ?: return null
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
            values.clear()
            values.put(MediaStore.Files.FileColumns.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        }.getOrNull()
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36).ifBlank { "clipforge_clip" }
    }
}
