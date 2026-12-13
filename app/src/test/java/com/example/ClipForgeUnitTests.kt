package com.example

import com.example.data.local.SubtitleCueEntity
import com.example.data.remote.YouTubeMetadataClient
import com.example.domain.AnalysisConfig
import com.example.domain.HybridClipAiRepository
import com.example.domain.formatSrtTimestamp
import com.example.domain.formatTimestampMs
import com.example.domain.formatVttTimestamp
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipForgeUnitTests {

    @Test
    fun parseYouTubeUrls_handlesStandardShortLiveShortsAndInvalid() {
        val client = YouTubeMetadataClient()

        val (id1, live1) = client.parseVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        assertEquals("dQw4w9WgXcQ", id1)
        assertFalse(live1)

        val (id2, live2) = client.parseVideoId("https://youtu.be/aqz-KE-bpKQ")
        assertEquals("aqz-KE-bpKQ", id2)
        assertFalse(live2)

        val (id3, live3) = client.parseVideoId("https://www.youtube.com/live/jfKfPfyJRdk")
        assertEquals("jfKfPfyJRdk", id3)
        assertTrue(live3)

        val (id4, live4) = client.parseVideoId("https://www.youtube.com/shorts/abc123XYZ09")
        assertEquals("abc123XYZ09", id4)
        assertFalse(live4)

        val (badId, _) = client.parseVideoId("https://vimeo.com/123456")
        assertNull(badId)
    }

    @Test
    fun subtitleTimestamps_formatCorrectlyForSrtAndVtt() {
        assertEquals("00:05", formatTimestampMs(5_200L))
        assertEquals("00:01:05,250", formatSrtTimestamp(65_250L))
        assertEquals("00:01:05.250", formatVttTimestamp(65_250L))
    }

    @Test
    fun sampleAiRepository_generatesBoundedScoredCandidates() = runTest {
        val repo = HybridClipAiRepository()
        val bundle = repo.analyzeProjectContent(
            projectId = "proj-1",
            videoTitle = "Studio Lighting Deep Dive",
            channelName = "Creator Lab",
            durationSeconds = 300,
            config = AnalysisConfig(targetDurationSec = 45, clipCount = 4),
            backendUrl = null,
            authToken = null
        )

        assertTrue(bundle.isSampleOutput)
        assertEquals(4, bundle.candidates.size)
        assertTrue(bundle.transcript.isNotEmpty())
        bundle.candidates.forEach { candidate ->
            assertTrue(candidate.scoreOverall in 0..100)
            assertTrue(candidate.endMs > candidate.startMs)
        }

        val cues = listOf(
            SubtitleCueEntity(
                clipId = "c1",
                startMs = 0L,
                endMs = 2000L,
                text = "First cue"
            )
        )
        val (translated, isSample) = repo.translateSubtitles(cues, "Spanish")
        assertTrue(isSample)
        assertTrue(translated.first().text.contains("ES Sample"))
    }
}
