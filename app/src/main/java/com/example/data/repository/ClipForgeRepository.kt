package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.ClipCandidateEntity
import com.example.data.local.ClipForgeDatabase
import com.example.data.local.ExportRecordEntity
import com.example.data.local.GeneratedClipEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.ProcessingJobEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SubtitleCueEntity
import com.example.data.local.TranscriptSegmentEntity
import com.example.data.local.UserSessionState
import com.example.data.remote.AuthRequest
import com.example.data.remote.ClipForgeApiService
import com.example.data.remote.YouTubeMetadataClient
import com.example.domain.AnalysisConfig
import com.example.domain.AspectRatioOption
import com.example.domain.ClipAiRepository
import com.example.domain.ClipJobWorker
import com.example.domain.ExportOutcome
import com.example.domain.FaceScanResult
import com.example.domain.FaceTrackingAnalyzer
import com.example.domain.FramingMode
import com.example.domain.HybridClipAiRepository
import com.example.domain.ProjectStatus
import com.example.domain.QualityPreset
import com.example.domain.SourceProviderType
import com.example.domain.SubtitleStylePreset
import com.example.domain.UserPlan
import com.example.domain.VideoExportEngine
import com.example.domain.YouTubeValidationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.util.UUID

class ClipForgeRepository(private val context: Context) {

    private val db = ClipForgeDatabase.getInstance(context)
    private val dao = db.clipForgeDao()
    val prefs = PreferencesStore(context)
    private val youtubeClient = YouTubeMetadataClient()
    private val aiRepository: ClipAiRepository = HybridClipAiRepository()
    private val faceAnalyzer = FaceTrackingAnalyzer(context)
    val exportEngine = VideoExportEngine(context)

    val sessionFlow: Flow<UserSessionState> = prefs.sessionFlow
    val projectsFlow: Flow<List<ProjectEntity>> = dao.observeAllProjects()
    val allClipsFlow: Flow<List<GeneratedClipEntity>> = dao.observeAllClips()
    val jobsFlow: Flow<List<ProcessingJobEntity>> = dao.observeAllJobs()
    val exportsFlow: Flow<List<ExportRecordEntity>> = dao.observeAllExports()

    fun observeProject(projectId: String): Flow<ProjectEntity?> = dao.observeProject(projectId)
    fun observeTranscript(projectId: String): Flow<List<TranscriptSegmentEntity>> = dao.observeTranscript(projectId)
    fun observeCandidates(projectId: String): Flow<List<ClipCandidateEntity>> = dao.observeCandidates(projectId)
    fun observeClipsForProject(projectId: String): Flow<List<GeneratedClipEntity>> = dao.observeClipsForProject(projectId)
    fun observeClip(clipId: String): Flow<GeneratedClipEntity?> = dao.observeClip(clipId)
    fun observeSubtitles(clipId: String): Flow<List<SubtitleCueEntity>> = dao.observeSubtitles(clipId)
    fun observeExportsForProject(projectId: String): Flow<List<ExportRecordEntity>> = dao.observeExportsForProject(projectId)

    suspend fun checkBackendHealth(baseUrl: String): Result<String> {
        return try {
            val health = ClipForgeApiService.create(baseUrl).healthCheck()
            prefs.setBackendConfig(baseUrl, true)
            Result.success("${health.service} v${health.version} (${health.status})")
        } catch (e: Exception) {
            prefs.setBackendConfig(baseUrl, false)
            Result.failure(e)
        }
    }

    suspend fun registerUser(name: String, email: String, password: String): Result<Unit> {
        val session = prefs.sessionFlow.first()
        // Try FastAPI backend if reachable; otherwise create isolated local studio account
        val remote = runCatching {
            val res = ClipForgeApiService.create(session.backendBaseUrl)
                .register(AuthRequest(email = email.trim(), password = password, display_name = name.trim()))
            prefs.saveAuthSession(
                userId = res.user_id,
                name = res.display_name,
                email = res.email,
                token = res.access_token,
                plan = if (res.plan.equals("PRO", true)) UserPlan.PRO else UserPlan.FREE
            )
            prefs.setBackendConfig(session.backendBaseUrl, true)
        }
        if (remote.isSuccess) return Result.success(Unit)

        if (email.isBlank() || !email.contains("@") || password.length < 6) {
            return Result.failure(IllegalArgumentException("Enter a valid email and a password of at least 6 characters."))
        }
        val localUid = "user_${email.trim().lowercase().hashCode().toUInt()}"
        prefs.saveAuthSession(
            userId = localUid,
            name = name.trim().ifBlank { email.substringBefore("@") },
            email = email.trim(),
            token = null,
            plan = UserPlan.FREE
        )
        return Result.success(Unit)
    }

    suspend fun loginUser(email: String, password: String): Result<Unit> {
        val session = prefs.sessionFlow.first()
        val remote = runCatching {
            val res = ClipForgeApiService.create(session.backendBaseUrl)
                .login(AuthRequest(email = email.trim(), password = password))
            prefs.saveAuthSession(
                userId = res.user_id,
                name = res.display_name,
                email = res.email,
                token = res.access_token,
                plan = if (res.plan.equals("PRO", true)) UserPlan.PRO else UserPlan.FREE
            )
            prefs.setBackendConfig(session.backendBaseUrl, true)
        }
        if (remote.isSuccess) return Result.success(Unit)

        if (email.isBlank() || !email.contains("@") || password.length < 6) {
            return Result.failure(IllegalArgumentException("Invalid email or password (min 6 characters)."))
        }
        val localUid = "user_${email.trim().lowercase().hashCode().toUInt()}"
        prefs.saveAuthSession(
            userId = localUid,
            name = email.substringBefore("@").replaceFirstChar { it.uppercase() },
            email = email.trim(),
            token = null,
            plan = session.plan
        )
        return Result.success(Unit)
    }

    suspend fun continueWithLocalWorkspace() {
        prefs.saveAuthSession(
            userId = "creator-studio-local",
            name = "Studio Creator",
            email = "studio@local.device",
            token = null,
            plan = UserPlan.FREE
        )
    }

    suspend fun validateYouTubeSource(url: String): YouTubeValidationResult {
        return youtubeClient.validateAndFetchMetadata(url)
    }

    suspend fun createProjectFromValidation(
        validation: YouTubeValidationResult,
        localVideoUri: Uri? = null,
        config: AnalysisConfig = AnalysisConfig()
    ): ProjectEntity {
        val session = prefs.sessionFlow.first()
        val localMeta = if (localVideoUri != null) {
            runCatching { faceAnalyzer.inspectLocalVideo(localVideoUri) }.getOrNull()
        } else null

        val sourceType = when {
            localVideoUri != null -> SourceProviderType.LOCAL_AUTHORIZED_IMPORT.name
            session.backendConnected -> SourceProviderType.BACKEND_AUTHORIZED_PIPELINE.name
            else -> SourceProviderType.YOUTUBE_OEMBED.name
        }

        val project = ProjectEntity(
            userId = session.userId,
            title = localMeta?.displayTitle ?: validation.title ?: "Untitled ClipForge Project",
            sourceUrl = validation.normalizedUrl.ifBlank { localVideoUri?.toString().orEmpty() },
            youtubeVideoId = validation.videoId,
            localVideoUri = localVideoUri?.toString(),
            sourceType = sourceType,
            channelName = validation.channelName ?: if (localVideoUri != null) "Device Media Import" else "YouTube Creator",
            thumbnailUrl = validation.thumbnailUrl,
            description = validation.legalNotice,
            durationSeconds = localMeta?.durationSec ?: validation.durationEstimateSec ?: 240,
            sourceWidth = localMeta?.width ?: validation.width ?: 1920,
            sourceHeight = localMeta?.height ?: validation.height ?: 1080,
            accessibilityStatus = if (localVideoUri != null) "AUTHORIZED_LOCAL_BYTES" else validation.accessibilityStatus,
            status = ProjectStatus.CREATED.name,
            progress = 0.05f,
            statusMessage = "Source validated & ready for analysis",
            targetDurationSec = config.targetDurationSec,
            aspectRatio = config.aspectRatio.name,
            framingMode = config.framingMode.name,
            qualityPreset = config.qualityPreset.name,
            subtitleStyle = config.subtitleStyle.name,
            subtitleLanguage = config.subtitleLanguage
        )
        dao.upsertProject(project)
        return project
    }

    suspend fun attachLocalVideoToProject(projectId: String, uri: Uri): ProjectEntity? {
        val existing = dao.getProjectById(projectId) ?: return null
        val meta = runCatching { faceAnalyzer.inspectLocalVideo(uri) }.getOrNull()
        val updated = existing.copy(
            localVideoUri = uri.toString(),
            sourceType = SourceProviderType.LOCAL_AUTHORIZED_IMPORT.name,
            accessibilityStatus = "AUTHORIZED_LOCAL_BYTES",
            durationSeconds = meta?.durationSec ?: existing.durationSeconds,
            sourceWidth = meta?.width ?: existing.sourceWidth,
            sourceHeight = meta?.height ?: existing.sourceHeight,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertProject(updated)
        // Update existing clips in project to reference the newly attached video URI
        val clips = dao.observeClipsForProject(projectId).first()
        if (clips.isNotEmpty()) {
            dao.upsertClips(clips.map { it.copy(sourceVideoUri = uri.toString()) })
        }
        return updated
    }

    suspend fun runAiAnalysis(projectId: String, config: AnalysisConfig): Result<String> {
        val project = dao.getProjectById(projectId)
            ?: return Result.failure(IllegalStateException("Project not found"))
        val session = prefs.sessionFlow.first()
        val jobId = UUID.randomUUID().toString()

        return try {
            dao.upsertProject(
                project.copy(
                    targetDurationSec = config.targetDurationSec,
                    aspectRatio = config.aspectRatio.name,
                    framingMode = config.framingMode.name,
                    qualityPreset = config.qualityPreset.name,
                    subtitleStyle = config.subtitleStyle.name,
                    subtitleLanguage = config.subtitleLanguage,
                    status = ProjectStatus.ANALYZING.name,
                    progress = 0.2f,
                    statusMessage = "Inspecting source & extracting speech segments...",
                    errorMessage = null,
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.upsertJob(
                ProcessingJobEntity(
                    id = jobId,
                    projectId = projectId,
                    title = "AI Analysis: ${project.title}",
                    jobType = "AI_ANALYSIS",
                    status = "RUNNING",
                    progress = 0.35f,
                    message = "Transcribing & scoring hook candidates"
                )
            )

            dao.updateProjectStatus(projectId, ProjectStatus.TRANSCRIBING.name, 0.45f, "Aligning speech timestamps...")
            val bundle = aiRepository.analyzeProjectContent(
                projectId = projectId,
                videoTitle = project.title,
                channelName = project.channelName,
                durationSeconds = project.durationSeconds,
                config = config,
                backendUrl = if (session.backendConnected) session.backendBaseUrl else null,
                authToken = session.authToken
            )

            dao.updateProjectStatus(projectId, ProjectStatus.DETECTING_MOMENTS.name, 0.78f, "Scoring hooks, emotion & story completeness...")
            dao.deleteTranscriptForProject(projectId)
            dao.insertTranscriptSegments(bundle.transcript)

            dao.deleteCandidatesForProject(projectId)
            dao.insertCandidates(bundle.candidates)

            dao.upsertProject(
                dao.getProjectById(projectId)!!.copy(
                    status = ProjectStatus.COMPLETED.name,
                    progress = 1f,
                    statusMessage = "Detected ${bundle.candidates.size} high-impact clip moments",
                    isAiSample = bundle.isSampleOutput,
                    updatedAt = System.currentTimeMillis()
                )
            )
            dao.upsertJob(
                ProcessingJobEntity(
                    id = jobId,
                    projectId = projectId,
                    title = "AI Analysis: ${project.title}",
                    jobType = "AI_ANALYSIS",
                    status = "COMPLETED",
                    progress = 1f,
                    message = bundle.noticeMessage
                )
            )
            prefs.incrementUsage(minutesDelta = (project.durationSeconds / 60).coerceAtLeast(1))
            Result.success(bundle.noticeMessage)
        } catch (e: Exception) {
            dao.updateProjectStatus(
                projectId = projectId,
                status = ProjectStatus.FAILED.name,
                progress = 0f,
                message = "Analysis failed",
                error = e.localizedMessage ?: "Unknown analysis error"
            )
            dao.upsertJob(
                ProcessingJobEntity(
                    id = jobId,
                    projectId = projectId,
                    title = "AI Analysis: ${project.title}",
                    jobType = "AI_ANALYSIS",
                    status = "FAILED",
                    progress = 0f,
                    message = e.localizedMessage ?: "Analysis failed"
                )
            )
            Result.failure(e)
        }
    }

    suspend fun toggleCandidateSelection(candidateId: String, selected: Boolean) {
        dao.setCandidateSelected(candidateId, selected)
    }

    suspend fun generateClipsFromCandidates(
        projectId: String,
        candidateIds: List<String>? = null
    ): Result<List<GeneratedClipEntity>> {
        val project = dao.getProjectById(projectId)
            ?: return Result.failure(IllegalStateException("Project not found"))
        val allCandidates = dao.getCandidatesSync(projectId)
        val targets = if (candidateIds != null) {
            allCandidates.filter { it.id in candidateIds }
        } else {
            allCandidates.filter { it.isSelected }.ifEmpty { allCandidates.take(3) }
        }
        if (targets.isEmpty()) {
            return Result.failure(IllegalStateException("Select at least one moment candidate to generate clips."))
        }

        val session = prefs.sessionFlow.first()
        val allowedCount = if (session.plan == UserPlan.PRO) targets.size else minOf(targets.size, UserPlan.FREE.maxClipsPerVideo)
        val selectedTargets = targets.take(allowedCount)

        dao.updateProjectStatus(projectId, ProjectStatus.GENERATING_CLIPS.name, 0.35f, "Reframing & syncing subtitles...")
        val framing = FramingMode.entries.firstOrNull { it.name == project.framingMode } ?: FramingMode.ACTIVE_SPEAKER
        val style = SubtitleStylePreset.entries.firstOrNull { it.name == project.subtitleStyle } ?: SubtitleStylePreset.VIRAL_SHORTS
        val localUri = project.localVideoUri?.let { Uri.parse(it) }

        val generated = mutableListOf<GeneratedClipEntity>()
        for (candidate in selectedTargets) {
            val faceScan = if (localUri != null) {
                faceAnalyzer.analyzeFacesInClip(localUri, candidate.startMs, candidate.endMs, framing)
            } else {
                FaceScanResult(
                    faces = emptyList(),
                    suggestedCropX = 0.5f,
                    suggestedCropY = 0.44f,
                    suggestedZoom = 1.05f,
                    summary = "Smart 9:16 Speaker Framing ready (attach device video for live ML Kit face tracking)."
                )
            }

            val clip = GeneratedClipEntity(
                projectId = projectId,
                candidateId = candidate.id,
                title = candidate.title,
                description = candidate.description,
                category = candidate.category,
                scoreOverall = candidate.scoreOverall,
                aspectRatio = project.aspectRatio,
                durationSec = candidate.durationSec,
                startMs = candidate.startMs,
                endMs = candidate.endMs,
                sourceVideoUri = project.localVideoUri,
                thumbnailUrl = project.thumbnailUrl,
                framingMode = project.framingMode,
                manualCropX = faceScan.suggestedCropX,
                manualCropY = faceScan.suggestedCropY,
                zoomScale = faceScan.suggestedZoom,
                detectedFacesCount = faceScan.faces.mapNotNull { it.trackingId }.distinct().size,
                faceTrackSummary = faceScan.summary,
                qualityPreset = project.qualityPreset,
                resolution = if (project.qualityPreset == QualityPreset.STANDARD.name) "P720" else "P1080",
                subtitleStyle = style.name,
                subtitleFont = style.defaultFont,
                subtitleFontSizeSp = style.defaultSizeSp,
                subtitleColorHex = style.defaultColorHex,
                highlightColorHex = style.defaultHighlightHex,
                subtitleBgOpacity = style.defaultBgOpacity,
                translatedLanguage = project.subtitleLanguage,
                isAiSample = candidate.isAiSample
            )
            dao.upsertClip(clip)
            val cues = buildCuesForClip(clip, candidate.transcriptSnippet)
            dao.deleteSubtitlesForClip(clip.id)
            dao.insertSubtitles(cues)
            generated.add(clip)
        }

        val jobId = UUID.randomUUID().toString()
        ClipJobWorker.enqueue(context, projectId, jobId, "${generated.size} clips from ${project.title}")
        return Result.success(generated)
    }

    suspend fun scanFacesForClip(clipId: String): Result<FaceScanResult> {
        val clip = dao.getClipById(clipId) ?: return Result.failure(IllegalStateException("Clip not found"))
        val framing = FramingMode.entries.firstOrNull { it.name == clip.framingMode } ?: FramingMode.ACTIVE_SPEAKER
        val uri = clip.sourceVideoUri?.let { Uri.parse(it) }
        val result = faceAnalyzer.analyzeFacesInClip(uri, clip.startMs, clip.endMs, framing)
        dao.updateClip(
            clip.copy(
                manualCropX = result.suggestedCropX,
                manualCropY = result.suggestedCropY,
                zoomScale = result.suggestedZoom,
                detectedFacesCount = result.faces.mapNotNull { it.trackingId }.distinct().size,
                faceTrackSummary = result.summary,
                updatedAt = System.currentTimeMillis()
            )
        )
        return Result.success(result)
    }

    suspend fun saveClip(clip: GeneratedClipEntity) {
        dao.updateClip(clip.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateSubtitleCue(cue: SubtitleCueEntity) {
        dao.updateSubtitleCue(cue.copy(isEdited = true))
    }

    suspend fun translateClipSubtitles(clipId: String, language: String): Result<Boolean> {
        val clip = dao.getClipById(clipId) ?: return Result.failure(IllegalStateException("Clip not found"))
        val cues = dao.getSubtitlesSync(clipId)
        val (translated, isSample) = aiRepository.translateSubtitles(cues, language)
        dao.insertSubtitles(translated)
        dao.updateClip(clip.copy(translatedLanguage = language, updatedAt = System.currentTimeMillis()))
        return Result.success(isSample)
    }

    suspend fun exportClipArtifact(clipId: String, format: String): Result<ExportOutcome> {
        val clip = dao.getClipById(clipId) ?: return Result.failure(IllegalStateException("Clip not found"))
        val cues = dao.getSubtitlesSync(clipId)
        val result = when (format.uppercase()) {
            "SRT" -> Result.success(exportEngine.exportSubtitleFile(clip, cues, "SRT"))
            "VTT" -> Result.success(exportEngine.exportSubtitleFile(clip, cues, "VTT"))
            else -> exportEngine.exportTrimmedMp4Clip(clip)
        }
        result.onSuccess { outcome ->
            dao.insertExportRecord(
                ExportRecordEntity(
                    projectId = clip.projectId,
                    clipId = clip.id,
                    clipTitle = clip.title,
                    format = outcome.format,
                    resolution = clip.resolution,
                    aspectRatio = clip.aspectRatio,
                    fileUri = outcome.uri.toString(),
                    fileName = outcome.fileName,
                    sizeBytes = outcome.sizeBytes
                )
            )
            val updated = when (outcome.format) {
                "SRT" -> clip.copy(exportedSrtUri = outcome.uri.toString(), status = "EXPORTED")
                "VTT" -> clip.copy(exportedVttUri = outcome.uri.toString(), status = "EXPORTED")
                else -> clip.copy(exportedVideoUri = outcome.uri.toString(), status = "EXPORTED")
            }
            dao.updateClip(updated)
            prefs.incrementUsage(exportsDelta = 1)
            ClipJobWorker.postCompletionNotification(context, "${clip.title} (${outcome.format})")
        }
        return result
    }

    suspend fun exportAllAsZip(clips: List<GeneratedClipEntity>): Result<ExportOutcome> {
        val map = clips.associate { it.id to dao.getSubtitlesSync(it.id) }
        val result = exportEngine.exportBatchZip(clips, map)
        result.onSuccess { outcome ->
            val first = clips.first()
            dao.insertExportRecord(
                ExportRecordEntity(
                    projectId = first.projectId,
                    clipId = first.id,
                    clipTitle = "${clips.size} Clips Bundle",
                    format = "ZIP",
                    resolution = first.resolution,
                    aspectRatio = first.aspectRatio,
                    fileUri = outcome.uri.toString(),
                    fileName = outcome.fileName,
                    sizeBytes = outcome.sizeBytes
                )
            )
            prefs.incrementUsage(exportsDelta = 1)
        }
        return result
    }

    suspend fun renameProject(projectId: String, newTitle: String) {
        if (newTitle.isNotBlank()) dao.renameProject(projectId, newTitle.trim())
    }

    suspend fun deleteProject(projectId: String) {
        dao.deleteProjectById(projectId)
    }

    suspend fun markAllNotificationsRead() = dao.markAllJobsRead()
    suspend fun clearCompletedNotifications() = dao.clearCompletedJobs()

    private fun buildCuesForClip(clip: GeneratedClipEntity, snippet: String): List<SubtitleCueEntity> {
        val words = snippet.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        val chunkCount = ((words.size + 4) / 5).coerceAtLeast(1)
        val totalMs = (clip.endMs - clip.startMs).coerceAtLeast(5_000L)
        val perChunkMs = totalMs / chunkCount
        return words.chunked(5).mapIndexed { idx, chunk ->
            val s = clip.startMs + idx * perChunkMs
            val e = (s + perChunkMs - 120L).coerceAtLeast(s + 800L)
            SubtitleCueEntity(
                clipId = clip.id,
                startMs = s,
                endMs = e,
                speaker = if (idx % 2 == 0) "Speaker 1" else "Speaker 2",
                text = chunk.joinToString(" "),
                highlightedWords = chunk.maxByOrNull { it.length }.orEmpty()
            )
        }
    }
}
