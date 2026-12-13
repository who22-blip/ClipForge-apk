package com.example.domain

import com.example.data.local.ClipCandidateEntity
import com.example.data.local.SubtitleCueEntity
import com.example.data.local.TranscriptSegmentEntity
import com.example.data.remote.AnalyzeProjectRequest
import com.example.data.remote.ClipForgeApiService

data class AiAnalysisBundle(
    val transcript: List<TranscriptSegmentEntity>,
    val candidates: List<ClipCandidateEntity>,
    val isSampleOutput: Boolean,
    val noticeMessage: String
)

interface ClipAiRepository {
    suspend fun analyzeProjectContent(
        projectId: String,
        videoTitle: String,
        channelName: String,
        durationSeconds: Int,
        config: AnalysisConfig,
        backendUrl: String?,
        authToken: String?
    ): AiAnalysisBundle

    suspend fun translateSubtitles(
        cues: List<SubtitleCueEntity>,
        targetLanguage: String
    ): Pair<List<SubtitleCueEntity>, Boolean>
}

class HybridClipAiRepository : ClipAiRepository {

    override suspend fun analyzeProjectContent(
        projectId: String,
        videoTitle: String,
        channelName: String,
        durationSeconds: Int,
        config: AnalysisConfig,
        backendUrl: String?,
        authToken: String?
    ): AiAnalysisBundle {
        // Attempt real FastAPI backend AI pipeline when user is authenticated against a configured server
        if (!backendUrl.isNullOrBlank() && !authToken.isNullOrBlank()) {
            val remoteResult = runCatching {
                val api = ClipForgeApiService.create(backendUrl)
                val response = api.analyzeProject(
                    bearer = "Bearer $authToken",
                    request = AnalyzeProjectRequest(
                        project_id = projectId,
                        clip_count = config.clipCount,
                        target_duration_sec = config.targetDurationSec
                    )
                )
                val segments = response.transcript.map { dto ->
                    TranscriptSegmentEntity(
                        id = dto.id,
                        projectId = projectId,
                        startMs = dto.start_ms,
                        endMs = dto.end_ms,
                        speaker = dto.speaker,
                        text = dto.text,
                        confidence = dto.confidence
                    )
                }
                val candidates = response.candidates.map { dto ->
                    ClipCandidateEntity(
                        id = dto.id,
                        projectId = projectId,
                        title = dto.title,
                        description = dto.description,
                        category = dto.category,
                        startMs = dto.start_ms,
                        endMs = dto.end_ms,
                        durationSec = dto.duration_sec,
                        transcriptSnippet = dto.transcript_snippet,
                        scoreOverall = dto.score_overall,
                        hookStrength = dto.hook_strength,
                        emotionalEngagement = dto.emotional_engagement,
                        storyCompleteness = dto.story_completeness,
                        audioEngagement = dto.audio_engagement,
                        visualEngagement = dto.visual_engagement,
                        informationDensity = dto.information_density,
                        recommendedAspect = dto.recommended_aspect,
                        suggestedCaptionStyle = dto.suggested_caption_style,
                        isAiSample = false,
                        isSelected = true
                    )
                }
                AiAnalysisBundle(
                    transcript = segments,
                    candidates = candidates,
                    isSampleOutput = false,
                    noticeMessage = "Analyzed by ClipForge AI Backend pipeline."
                )
            }.getOrNull()

            if (remoteResult != null && remoteResult.candidates.isNotEmpty()) {
                return remoteResult
            }
        }

        // Fallback when Firebase AI Logic is disabled and no remote backend is active:
        // Clearly labeled sample AI intelligence results routed through the single ClipAiRepository interface.
        return buildSampleAiBundle(
            projectId = projectId,
            videoTitle = videoTitle,
            channelName = channelName,
            durationSeconds = durationSeconds,
            config = config
        )
    }

    override suspend fun translateSubtitles(
        cues: List<SubtitleCueEntity>,
        targetLanguage: String
    ): Pair<List<SubtitleCueEntity>, Boolean> {
        if (targetLanguage == "English") return cues to false
        val prefix = when (targetLanguage) {
            "Spanish" -> "[ES Sample] "
            "French" -> "[FR Sample] "
            "German" -> "[DE Sample] "
            "Hindi" -> "[HI Sample] "
            "Japanese" -> "[JA Sample] "
            else -> "[$targetLanguage Sample] "
        }
        val translated = cues.map { cue ->
            val cleaned = cue.text.replace(Regex("^\\[[A-Z]{2,}.*?Sample]\\s*"), "")
            cue.copy(text = "$prefix$cleaned", isEdited = true)
        }
        return translated to true
    }

    private fun buildSampleAiBundle(
        projectId: String,
        videoTitle: String,
        channelName: String,
        durationSeconds: Int,
        config: AnalysisConfig
    ): AiAnalysisBundle {
        val totalMs = (durationSeconds.coerceAtLeast(180)) * 1000L
        val targetMs = (config.targetDurationSec.coerceIn(15, 120)) * 1000L
        val safeTopic = videoTitle.take(48).ifBlank { "Creator Discussion" }

        val segments = listOf(
            TranscriptSegmentEntity(
                projectId = projectId,
                startMs = 12_000L,
                endMs = 28_000L,
                speaker = "Host",
                text = "Here is the exact mistake 90% of creators make when launching $safeTopic — and what changed everything for us."
            ),
            TranscriptSegmentEntity(
                projectId = projectId,
                startMs = 28_000L,
                endMs = 52_000L,
                speaker = channelName.ifBlank { "Guest" },
                text = "The turning point wasn't better gear. It was cutting the first twelve seconds of fluff and opening directly on the core tension."
            ),
            TranscriptSegmentEntity(
                projectId = projectId,
                startMs = 74_000L,
                endMs = 108_000L,
                speaker = "Host",
                text = "Wait, hold on — did that single framing change really double viewer retention past the thirty-second mark?"
            ),
            TranscriptSegmentEntity(
                projectId = projectId,
                startMs = 108_000L,
                endMs = 142_000L,
                speaker = channelName.ifBlank { "Guest" },
                text = "Yes, because vertical viewers decide in 1.8 seconds whether the speaker feels locked in and emotionally present."
            ),
            TranscriptSegmentEntity(
                projectId = projectId,
                startMs = 156_000L,
                endMs = (totalMs - 10_000L).coerceAtLeast(178_000L),
                speaker = "Host",
                text = "Let's break down the three-step repeatable framework you can apply on your next shoot today."
            )
        )

        val templates = listOf(
            CandidateSeed(
                title = "The 1.8-Second Hook Mistake",
                description = "Sample AI moment: Strong cold-open contrarian hook with complete setup and payoff.",
                category = MomentCategory.HOOK.name,
                startOffset = 12_000L,
                snippet = "Here is the exact mistake 90% of creators make — cutting the fluff and opening directly on tension.",
                overall = 94, hook = 97, emotion = 86, completeness = 95, audio = 91, visual = 89, density = 92,
                style = config.subtitleStyle.name
            ),
            CandidateSeed(
                title = "Why Retention Doubled Overnight",
                description = "Sample AI moment: Surprising debate exchange with clear speaker contrast.",
                category = MomentCategory.CONTROVERSIAL.name,
                startOffset = 72_000L,
                snippet = "Did that single framing change really double retention past the thirty-second mark?",
                overall = 89, hook = 90, emotion = 84, completeness = 91, audio = 88, visual = 87, density = 89,
                style = SubtitleStylePreset.BOLD_CAPTIONS.name
            ),
            CandidateSeed(
                title = "3-Step Vertical Creator Framework",
                description = "Sample AI moment: High information-density educational breakdown with clean ending.",
                category = MomentCategory.EDUCATIONAL.name,
                startOffset = 148_000L,
                snippet = "Here is the three-step repeatable framework you can apply on your next shoot today.",
                overall = 86, hook = 84, emotion = 78, completeness = 93, audio = 85, visual = 83, density = 95,
                style = SubtitleStylePreset.EDUCATIONAL.name
            ),
            CandidateSeed(
                title = "Behind the Scenes Turning Point",
                description = "Sample AI moment: Relatable emotional story arc with zero dead air.",
                category = MomentCategory.EMOTIONAL.name,
                startOffset = 42_000L,
                snippet = "The turning point wasn't better gear — it was telling the honest story behind the failure.",
                overall = 83, hook = 81, emotion = 93, completeness = 88, audio = 82, visual = 80, density = 79,
                style = SubtitleStylePreset.CINEMATIC.name
            ),
            CandidateSeed(
                title = "Rapid-Fire Q&A Punchline",
                description = "Sample AI moment: Fast-paced humorous reaction suited for vertical cuts.",
                category = MomentCategory.FUNNY.name,
                startOffset = 112_000L,
                snippet = "Wait — we spent four hours lighting that shot and the phone clip outperformed it?",
                overall = 79, hook = 85, emotion = 88, completeness = 80, audio = 84, visual = 78, density = 72,
                style = SubtitleStylePreset.KARAOKE.name
            )
        )

        val candidates = templates.take(config.clipCount.coerceIn(1, templates.size)).mapIndexed { idx, seed ->
            val maxStart = (totalMs - targetMs).coerceAtLeast(0L)
            val start = seed.startOffset.coerceAtMost(maxStart)
            val end = (start + targetMs).coerceAtMost(totalMs)
            val actualSec = ((end - start) / 1000L).toInt().coerceAtLeast(15)
            ClipCandidateEntity(
                projectId = projectId,
                title = seed.title,
                description = seed.description,
                category = seed.category,
                startMs = start,
                endMs = end,
                durationSec = actualSec,
                transcriptSnippet = seed.snippet,
                scoreOverall = seed.overall,
                hookStrength = seed.hook,
                emotionalEngagement = seed.emotion,
                storyCompleteness = seed.completeness,
                audioEngagement = seed.audio,
                visualEngagement = seed.visual,
                informationDensity = seed.density,
                recommendedAspect = config.aspectRatio.name,
                suggestedCaptionStyle = seed.style,
                isAiSample = true,
                isSelected = idx < 3,
                isDuplicateSuspected = false
            )
        }

        return AiAnalysisBundle(
            transcript = segments,
            candidates = candidates,
            isSampleOutput = true,
            noticeMessage = "Sample AI output active — Live Gemini analysis requires Firebase AI Logic or a connected ClipForge backend server."
        )
    }

    private data class CandidateSeed(
        val title: String,
        val description: String,
        val category: String,
        val startOffset: Long,
        val snippet: String,
        val overall: Int,
        val hook: Int,
        val emotion: Int,
        val completeness: Int,
        val audio: Int,
        val visual: Int,
        val density: Int,
        val style: String
    )
}
