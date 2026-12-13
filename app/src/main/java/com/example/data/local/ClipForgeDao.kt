package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipForgeDao {

    // Projects
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAllProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    fun observeProject(projectId: String): Flow<ProjectEntity?>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    suspend fun getProjectById(projectId: String): ProjectEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProject(project: ProjectEntity)

    @Query("UPDATE projects SET title = :title, updatedAt = :updatedAt WHERE id = :projectId")
    suspend fun renameProject(projectId: String, title: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE projects SET status = :status, progress = :progress, statusMessage = :message, errorMessage = :error, updatedAt = :updatedAt WHERE id = :projectId")
    suspend fun updateProjectStatus(
        projectId: String,
        status: String,
        progress: Float,
        message: String,
        error: String? = null,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: String)

    // Transcripts
    @Query("SELECT * FROM transcript_segments WHERE projectId = :projectId ORDER BY startMs ASC")
    fun observeTranscript(projectId: String): Flow<List<TranscriptSegmentEntity>>

    @Query("SELECT * FROM transcript_segments WHERE projectId = :projectId ORDER BY startMs ASC")
    suspend fun getTranscriptSync(projectId: String): List<TranscriptSegmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranscriptSegments(segments: List<TranscriptSegmentEntity>)

    @Query("DELETE FROM transcript_segments WHERE projectId = :projectId")
    suspend fun deleteTranscriptForProject(projectId: String)

    // Clip Candidates
    @Query("SELECT * FROM clip_candidates WHERE projectId = :projectId ORDER BY scoreOverall DESC")
    fun observeCandidates(projectId: String): Flow<List<ClipCandidateEntity>>

    @Query("SELECT * FROM clip_candidates WHERE projectId = :projectId ORDER BY scoreOverall DESC")
    suspend fun getCandidatesSync(projectId: String): List<ClipCandidateEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCandidates(candidates: List<ClipCandidateEntity>)

    @Query("UPDATE clip_candidates SET isSelected = :selected WHERE id = :candidateId")
    suspend fun setCandidateSelected(candidateId: String, selected: Boolean)

    @Query("DELETE FROM clip_candidates WHERE projectId = :projectId")
    suspend fun deleteCandidatesForProject(projectId: String)

    // Generated Clips
    @Query("SELECT * FROM generated_clips ORDER BY updatedAt DESC")
    fun observeAllClips(): Flow<List<GeneratedClipEntity>>

    @Query("SELECT * FROM generated_clips WHERE projectId = :projectId ORDER BY scoreOverall DESC")
    fun observeClipsForProject(projectId: String): Flow<List<GeneratedClipEntity>>

    @Query("SELECT * FROM generated_clips WHERE id = :clipId")
    fun observeClip(clipId: String): Flow<GeneratedClipEntity?>

    @Query("SELECT * FROM generated_clips WHERE id = :clipId")
    suspend fun getClipById(clipId: String): GeneratedClipEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClip(clip: GeneratedClipEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertClips(clips: List<GeneratedClipEntity>)

    @Update
    suspend fun updateClip(clip: GeneratedClipEntity)

    @Query("DELETE FROM generated_clips WHERE id = :clipId")
    suspend fun deleteClipById(clipId: String)

    // Subtitle Cues
    @Query("SELECT * FROM subtitle_cues WHERE clipId = :clipId ORDER BY startMs ASC")
    fun observeSubtitles(clipId: String): Flow<List<SubtitleCueEntity>>

    @Query("SELECT * FROM subtitle_cues WHERE clipId = :clipId ORDER BY startMs ASC")
    suspend fun getSubtitlesSync(clipId: String): List<SubtitleCueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtitles(cues: List<SubtitleCueEntity>)

    @Update
    suspend fun updateSubtitleCue(cue: SubtitleCueEntity)

    @Query("DELETE FROM subtitle_cues WHERE clipId = :clipId")
    suspend fun deleteSubtitlesForClip(clipId: String)

    // Processing Jobs & Notifications
    @Query("SELECT * FROM processing_jobs ORDER BY updatedAt DESC")
    fun observeAllJobs(): Flow<List<ProcessingJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertJob(job: ProcessingJobEntity)

    @Query("UPDATE processing_jobs SET isRead = 1")
    suspend fun markAllJobsRead()

    @Query("DELETE FROM processing_jobs WHERE status IN ('COMPLETED', 'FAILED')")
    suspend fun clearCompletedJobs()

    // Exports
    @Query("SELECT * FROM export_records ORDER BY createdAt DESC")
    fun observeAllExports(): Flow<List<ExportRecordEntity>>

    @Query("SELECT * FROM export_records WHERE projectId = :projectId ORDER BY createdAt DESC")
    fun observeExportsForProject(projectId: String): Flow<List<ExportRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExportRecord(record: ExportRecordEntity)

    @Query("DELETE FROM projects")
    suspend fun clearAllProjects()
}
