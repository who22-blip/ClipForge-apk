package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val userId: String,
    val title: String,
    val sourceUrl: String,
    val youtubeVideoId: String? = null,
    val localVideoUri: String? = null,
    val sourceType: String,
    val channelName: String,
    val thumbnailUrl: String? = null,
    val description: String = "",
    val durationSeconds: Int = 0,
    val sourceWidth: Int = 1920,
    val sourceHeight: Int = 1080,
    val accessibilityStatus: String = "OFFICIAL_METADATA_ONLY",
    val status: String = "CREATED",
    val progress: Float = 0f,
    val statusMessage: String = "Project created",
    val errorMessage: String? = null,
    val isAiSample: Boolean = true,
    val targetDurationSec: Int = 45,
    val aspectRatio: String = "VERTICAL_9_16",
    val framingMode: String = "ACTIVE_SPEAKER",
    val qualityPreset: String = "STANDARD",
    val subtitleStyle: String = "VIRAL_SHORTS",
    val subtitleLanguage: String = "English",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transcript_segments",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class TranscriptSegmentEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val startMs: Long,
    val endMs: Long,
    val speaker: String,
    val text: String,
    val confidence: Float = 0.94f
)

@Entity(
    tableName = "clip_candidates",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class ClipCandidateEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val title: String,
    val description: String,
    val category: String,
    val startMs: Long,
    val endMs: Long,
    val durationSec: Int,
    val transcriptSnippet: String,
    val scoreOverall: Int,
    val hookStrength: Int,
    val emotionalEngagement: Int,
    val storyCompleteness: Int,
    val audioEngagement: Int,
    val visualEngagement: Int,
    val informationDensity: Int,
    val recommendedAspect: String = "VERTICAL_9_16",
    val suggestedCaptionStyle: String = "VIRAL_SHORTS",
    val isAiSample: Boolean = true,
    val isSelected: Boolean = true,
    val isDuplicateSuspected: Boolean = false
)

@Entity(
    tableName = "generated_clips",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["projectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("projectId")]
)
data class GeneratedClipEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val candidateId: String? = null,
    val title: String,
    val description: String,
    val category: String = "HOOK",
    val scoreOverall: Int = 85,
    val aspectRatio: String = "VERTICAL_9_16",
    val durationSec: Int = 30,
    val startMs: Long = 0L,
    val endMs: Long = 30_000L,
    val sourceVideoUri: String? = null,
    val thumbnailUrl: String? = null,
    // Face tracking & framing
    val framingMode: String = "ACTIVE_SPEAKER",
    val manualCropX: Float = 0.5f,
    val manualCropY: Float = 0.45f,
    val zoomScale: Float = 1.0f,
    val smoothTransitions: Boolean = true,
    val detectedFacesCount: Int = 0,
    val faceTrackSummary: String = "Centered speaker framing ready",
    // Quality enhancements
    val qualityPreset: String = "STANDARD",
    val resolution: String = "P720",
    val fps: Int = 30,
    val bitrateMbps: Int = 8,
    val codec: String = "H264",
    val brightness: Float = 0.0f,
    val contrast: Float = 1.05f,
    val saturation: Float = 1.08f,
    val sharpness: Float = 0.25f,
    val warmth: Float = 0.0f,
    val noiseReduction: Float = 0.2f,
    val audioNormalize: Boolean = true,
    val stabilization: Boolean = false,
    val aiUpscale: Boolean = false,
    val lowLightBoost: Boolean = false,
    val deartifact: Boolean = false,
    val detailRestoration: Boolean = false,
    val frameInterpolation: Boolean = false,
    // Subtitle styling
    val subtitleStyle: String = "VIRAL_SHORTS",
    val subtitleFont: String = "Space Grotesk",
    val subtitleFontSizeSp: Int = 22,
    val subtitleColorHex: String = "#FFFFFF",
    val subtitleBgOpacity: Float = 0.0f,
    val subtitleOutline: Boolean = true,
    val subtitleShadow: Boolean = true,
    val subtitlePosition: String = "BOTTOM_SAFE",
    val highlightColorHex: String = "#00E5C3",
    val subtitleAnimation: String = "POP_WORD",
    val subtitleLineSpacing: Float = 1.15f,
    val safeAreaBottomDp: Int = 72,
    val translatedLanguage: String = "English",
    // Export state
    val status: String = "READY",
    val exportedVideoUri: String? = null,
    val exportedSrtUri: String? = null,
    val exportedVttUri: String? = null,
    val isAiSample: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "subtitle_cues",
    foreignKeys = [
        ForeignKey(
            entity = GeneratedClipEntity::class,
            parentColumns = ["id"],
            childColumns = ["clipId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("clipId")]
)
data class SubtitleCueEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val clipId: String,
    val startMs: Long,
    val endMs: Long,
    val speaker: String = "Speaker 1",
    val text: String,
    val highlightedWords: String = "",
    val isEdited: Boolean = false
)

@Entity(tableName = "processing_jobs")
data class ProcessingJobEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val clipId: String? = null,
    val title: String,
    val jobType: String,
    val status: String,
    val progress: Float = 0f,
    val message: String,
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "export_records")
data class ExportRecordEntity(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val projectId: String,
    val clipId: String,
    val clipTitle: String,
    val format: String,
    val resolution: String,
    val aspectRatio: String,
    val fileUri: String,
    val fileName: String,
    val sizeBytes: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)
