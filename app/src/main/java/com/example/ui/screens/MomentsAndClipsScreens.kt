package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ClipCandidateEntity
import com.example.data.local.GeneratedClipEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SubtitleCueEntity
import com.example.domain.ClipSortOption
import com.example.domain.formatTimestampMs
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.components.ClipPreviewStage
import com.example.ui.components.ScoreRingBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonSpark
import com.example.ui.theme.CyanPulse
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterestingMomentsScreen(
    project: ProjectEntity?,
    candidates: List<ClipCandidateEntity>,
    sortOption: ClipSortOption,
    onSelectSort: (ClipSortOption) -> Unit,
    onToggleCandidate: (String, Boolean) -> Unit,
    onGenerateSelected: () -> Unit,
    onGenerateSingle: (String) -> Unit,
    onBack: () -> Unit
) {
    val selectedCount = candidates.count { it.isSelected }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Interesting Moments (${candidates.size})") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AiSampleNoticeBanner(isSample = project?.isAiSample ?: candidates.any { it.isAiSample })
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ClipSortOption.entries) { option ->
                        FilterChip(
                            selected = sortOption == option,
                            onClick = { onSelectSort(option) },
                            label = { Text(option.label) }
                        )
                    }
                }
            }
            items(candidates, key = { it.id }) { candidate ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(
                        1.dp,
                        if (candidate.isSelected) CyanPulse.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = candidate.isSelected,
                                onCheckedChange = { onToggleCandidate(candidate.id, it) }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(candidate.title, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${formatTimestampMs(candidate.startMs)} – ${formatTimestampMs(candidate.endMs)} · ${candidate.durationSec}s · ${candidate.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPulse
                                )
                            }
                            ScoreRingBadge(score = candidate.scoreOverall, sizeDp = 46)
                        }

                        Text(
                            text = candidate.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "\"${candidate.transcriptSnippet}\"",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Multi-factor score breakdown
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ScoreMiniBar("Hook", candidate.hookStrength, Modifier.weight(1f))
                            ScoreMiniBar("Emotion", candidate.emotionalEngagement, Modifier.weight(1f))
                            ScoreMiniBar("Story", candidate.storyCompleteness, Modifier.weight(1f))
                            ScoreMiniBar("Info", candidate.informationDensity, Modifier.weight(1f))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = "${candidate.recommendedAspect.replace("_", " ")} · ${candidate.suggestedCaptionStyle.replace("_", " ")}",
                                color = CrimsonSpark
                            )
                            TextButton(
                                onClick = { onGenerateSingle(candidate.id) },
                                modifier = Modifier.testTag("generate_single_clip_${candidate.id}")
                            ) {
                                Text("Generate 1 Clip")
                            }
                        }
                    }
                }
            }
        }

        Surface(
            tonalElevation = 4.dp,
            color = MaterialTheme.colorScheme.surface
        ) {
            Button(
                onClick = onGenerateSelected,
                enabled = selectedCount > 0,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(52.dp)
                    .testTag("generate_selected_clips_button")
            ) {
                Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Generate $selectedCount Selected Clip(s)")
            }
        }
    }
}

@Composable
private fun ScoreMiniBar(label: String, score: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$score", style = MaterialTheme.typography.labelSmall)
        }
        Spacer(Modifier.height(3.dp))
        LinearProgressIndicator(
            progress = { (score / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClipGenerationResultsScreen(
    title: String,
    clips: List<GeneratedClipEntity>,
    onPreviewClip: (GeneratedClipEntity) -> Unit,
    onEditClip: (GeneratedClipEntity) -> Unit,
    onExportClip: (GeneratedClipEntity) -> Unit,
    onRegenerateAll: (() -> Unit)? = null,
    onBatchZip: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            },
            actions = {
                if (onRegenerateAll != null) {
                    IconButton(onClick = onRegenerateAll) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Regenerate clips")
                    }
                }
            }
        )

        if (clips.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Image(
                        painter = painterResource(R.drawable.img_empty_clips),
                        contentDescription = "No generated clips",
                        modifier = Modifier.size(150.dp).clip(MaterialTheme.shapes.large),
                        contentScale = ContentScale.Crop
                    )
                    Text("No Generated Clips Yet", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Analyze a YouTube link or imported video to generate reframed shorts with synchronized captions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (clips.any { it.isAiSample }) {
                    item { AiSampleNoticeBanner(isSample = true) }
                }
                items(clips, key = { it.id }) { clip ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onPreviewClip(clip) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                ScoreRingBadge(score = clip.scoreOverall, sizeDp = 46)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(clip.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${clip.durationSec}s · ${clip.aspectRatio.replace("_", " ")} · ${clip.subtitleStyle.replace("_", " ")}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(label = clip.status, color = CyanPulse)
                            }
                            Text(
                                text = clip.faceTrackSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onPreviewClip(clip) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Preview")
                                }
                                Button(
                                    onClick = { onEditClip(clip) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Studio")
                                }
                                OutlinedButton(
                                    onClick = { onExportClip(clip) }
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = "Export clip", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            if (onBatchZip != null) {
                Surface(tonalElevation = 4.dp) {
                    OutlinedButton(
                        onClick = onBatchZip,
                        modifier = Modifier.fillMaxWidth().padding(16.dp).height(48.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Download All ${clips.size} Clips & Subtitles (ZIP)")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoPreviewScreen(
    clip: GeneratedClipEntity?,
    cues: List<SubtitleCueEntity>,
    onOpenEditor: (String) -> Unit,
    onOpenExport: (String) -> Unit,
    onBack: () -> Unit
) {
    var isPlaying by remember { mutableStateOf(false) }
    var beforeAfter by remember { mutableStateOf(false) }
    var playheadMs by remember(clip?.id) { mutableStateOf(clip?.startMs ?: 0L) }

    LaunchedEffect(isPlaying, clip?.id) {
        if (isPlaying && clip != null) {
            while (isPlaying) {
                delay(200L)
                playheadMs += 200L
                if (playheadMs >= clip.endMs) playheadMs = clip.startMs
            }
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text(clip?.title ?: "Video Preview", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(onClick = { beforeAfter = !beforeAfter }) {
                    Icon(Icons.Filled.Compare, contentDescription = "Toggle before/after preview")
                }
            }
        )

        if (clip == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Clip not found.") }
        } else {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AiSampleNoticeBanner(isSample = clip.isAiSample)

                ClipPreviewStage(
                    clip = clip,
                    cues = cues,
                    playheadMs = playheadMs,
                    isPlaying = isPlaying,
                    showBeforeAfterSplit = beforeAfter,
                    onPlayerPositionChanged = { pos -> playheadMs = pos }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(onClick = { isPlaying = !isPlaying }) {
                        Icon(
                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play"
                        )
                    }
                    Slider(
                        value = playheadMs.toFloat().coerceIn(clip.startMs.toFloat(), clip.endMs.toFloat().coerceAtLeast(clip.startMs + 1000f)),
                        onValueChange = { playheadMs = it.toLong() },
                        valueRange = clip.startMs.toFloat()..clip.endMs.toFloat().coerceAtLeast(clip.startMs + 1000f),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatTimestampMs(playheadMs - clip.startMs),
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(
                        onClick = { onOpenEditor(clip.id) },
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Studio Editor")
                    }
                    Button(
                        onClick = { onOpenExport(clip.id) },
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Export")
                    }
                }
            }
        }
    }
}
