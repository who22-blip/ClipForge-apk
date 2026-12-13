package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FaceRetouchingNatural
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.GeneratedClipEntity
import com.example.data.local.SubtitleCueEntity
import com.example.domain.AspectRatioOption
import com.example.domain.FramingMode
import com.example.domain.QualityPreset
import com.example.domain.ResolutionOption
import com.example.domain.SubtitleStylePreset
import com.example.domain.formatTimestampMs
import com.example.ui.components.ClipPreviewStage
import com.example.ui.components.ProBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonSpark
import com.example.ui.theme.CyanPulse
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedVideoEditorScreen(
    clip: GeneratedClipEntity?,
    cues: List<SubtitleCueEntity>,
    canUndo: Boolean,
    canRedo: Boolean,
    onUpdateClip: ((GeneratedClipEntity) -> GeneratedClipEntity) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onOpenFaceTracking: (String) -> Unit,
    onOpenEnhancement: (String) -> Unit,
    onOpenSubtitles: (String) -> Unit,
    onOpenExport: (String) -> Unit,
    onBack: (() -> Unit)? = null
) {
    var isPlaying by remember { mutableStateOf(false) }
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
            title = { Text("Studio Editor", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            },
            actions = {
                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Undo")
                }
                IconButton(onClick = onRedo, enabled = canRedo) {
                    Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Redo")
                }
                if (clip != null) {
                    IconButton(
                        onClick = {
                            onUpdateClip {
                                it.copy(
                                    manualCropX = 0.5f,
                                    manualCropY = 0.45f,
                                    zoomScale = 1.0f,
                                    brightness = 0f,
                                    contrast = 1.05f,
                                    saturation = 1.08f,
                                    warmth = 0f
                                )
                            }
                        }
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = "Reset changes")
                    }
                }
            }
        )

        if (clip == null) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(
                    "Select or generate a clip from Home or Clips to edit it in the Studio.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ClipPreviewStage(
                    clip = clip,
                    cues = cues,
                    playheadMs = playheadMs,
                    isPlaying = isPlaying,
                    onPlayerPositionChanged = { playheadMs = it }
                )

                // Playback bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { isPlaying = !isPlaying }) {
                        Icon(
                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play"
                        )
                    }
                    Text(
                        text = "${formatTimestampMs(playheadMs)} / ${formatTimestampMs(clip.endMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPulse
                    )
                    Spacer(Modifier.weight(1f))
                    AspectRatioOption.entries.forEach { aspect ->
                        FilterChip(
                            selected = clip.aspectRatio == aspect.name,
                            onClick = { onUpdateClip { it.copy(aspectRatio = aspect.name) } },
                            label = { Text(aspect.label) },
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }

                // Mobile-friendly Touch Trim Timeline + Audio + Subtitle Tracks
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val maxRangeMs = maxOf(clip.endMs + 15_000L, 60_000L).toFloat()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Timeline & Trim Handles", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${formatTimestampMs(clip.startMs)} → ${formatTimestampMs(clip.endMs)} (${clip.durationSec}s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanPulse
                            )
                        }
                        RangeSlider(
                            value = clip.startMs.toFloat().coerceIn(0f, maxRangeMs - 5000f)..clip.endMs.toFloat().coerceIn(5000f, maxRangeMs),
                            onValueChange = { range ->
                                val s = range.start.toLong()
                                val e = range.endInclusive.toLong().coerceAtLeast(s + 5000L)
                                playheadMs = s
                                onUpdateClip {
                                    it.copy(
                                        startMs = s,
                                        endMs = e,
                                        durationSec = ((e - s) / 1000L).toInt().coerceAtLeast(5)
                                    )
                                }
                            },
                            valueRange = 0f..maxRangeMs
                        )
                        // Visual Audio Track & Subtitle Track bars
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = CyanPulse, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Audio Track · ${if (clip.audioNormalize) "Normalized -14 LUFS" else "Raw"}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                .clickable { onOpenSubtitles(clip.id) }
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Subtitles, contentDescription = null, tint = CrimsonSpark, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Subtitle Track · ${cues.size} cues (${clip.subtitleStyle.replace("_", " ")}) — tap to edit",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }

                // Studio Tool Cards (Face Tracking, Enhancement, Subtitles)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StudioToolButton(
                        icon = Icons.Filled.CenterFocusStrong,
                        label = "Face Track",
                        onClick = { onOpenFaceTracking(clip.id) },
                        modifier = Modifier.weight(1f).testTag("editor_face_tracking_button")
                    )
                    StudioToolButton(
                        icon = Icons.Filled.AutoFixHigh,
                        label = "Enhance",
                        onClick = { onOpenEnhancement(clip.id) },
                        modifier = Modifier.weight(1f).testTag("editor_enhance_button")
                    )
                    StudioToolButton(
                        icon = Icons.Filled.Subtitles,
                        label = "Subtitles",
                        onClick = { onOpenSubtitles(clip.id) },
                        modifier = Modifier.weight(1f).testTag("editor_subtitles_button")
                    )
                }

                Button(
                    onClick = { onOpenExport(clip.id) },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("editor_export_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export Ready-to-Publish Clip")
                }
            }
        }
    }
}

@Composable
private fun StudioToolButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, tint = CyanPulse)
            Spacer(Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FaceTrackingSettingsScreen(
    clip: GeneratedClipEntity?,
    cues: List<SubtitleCueEntity>,
    isPro: Boolean,
    onUpdateClip: ((GeneratedClipEntity) -> GeneratedClipEntity) -> Unit,
    onRunMlKitScan: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Face Tracking & Reframing") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                ClipPreviewStage(
                    clip = clip,
                    cues = cues,
                    playheadMs = clip.startMs,
                    isPlaying = false,
                    showTrackingReticle = true
                )

                StatusPill(label = clip.faceTrackSummary, color = CyanPulse)

                Button(
                    onClick = { onRunMlKitScan(clip.id) },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("run_mlkit_face_scan_button")
                ) {
                    Icon(Icons.Filled.FaceRetouchingNatural, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Run On-Device ML Kit Face Scan")
                }

                Text("Framing Mode (Zero Black Bars · Full 9:16 Coverage)", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FramingMode.entries.forEach { mode ->
                        FilterChip(
                            selected = clip.framingMode == mode.name,
                            onClick = { onUpdateClip { it.copy(framingMode = mode.name) } },
                            label = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(mode.label)
                                    if (mode.isPro && !isPro) {
                                        Spacer(Modifier.width(4.dp))
                                        ProBadge()
                                    }
                                }
                            }
                        )
                    }
                }

                Text("Horizontal Pan (X: ${(clip.manualCropX * 100).toInt()}%)", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = clip.manualCropX,
                    onValueChange = { x -> onUpdateClip { it.copy(manualCropX = x, framingMode = FramingMode.MANUAL_REFRAME.name) } },
                    valueRange = 0.15f..0.85f
                )

                Text("Vertical Anchor (Y: ${(clip.manualCropY * 100).toInt()}%)", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = clip.manualCropY,
                    onValueChange = { y -> onUpdateClip { it.copy(manualCropY = y, framingMode = FramingMode.MANUAL_REFRAME.name) } },
                    valueRange = 0.2f..0.8f
                )

                Text("Intelligent Zoom (${String.format("%.2f", clip.zoomScale)}x)", style = MaterialTheme.typography.titleSmall)
                Slider(
                    value = clip.zoomScale,
                    onValueChange = { z -> onUpdateClip { it.copy(zoomScale = z) } },
                    valueRange = 1.0f..1.8f
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Smooth Speaker Switch Transitions", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = clip.smoothTransitions,
                        onCheckedChange = { checked -> onUpdateClip { it.copy(smoothTransitions = checked) } }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QualityEnhancementSettingsScreen(
    clip: GeneratedClipEntity?,
    cues: List<SubtitleCueEntity>,
    isPro: Boolean,
    onUpdateClip: ((GeneratedClipEntity) -> GeneratedClipEntity) -> Unit,
    onBack: () -> Unit
) {
    var showBeforeAfter by remember { mutableStateOf(true) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Quality Enhancement") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ClipPreviewStage(
                    clip = clip,
                    cues = cues,
                    playheadMs = clip.startMs,
                    isPlaying = false,
                    showBeforeAfterSplit = showBeforeAfter,
                    showTrackingReticle = false
                )

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Before / After Split Preview", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = showBeforeAfter, onCheckedChange = { showBeforeAfter = it })
                }

                Text("Quality Preset", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QualityPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = clip.qualityPreset == preset.name,
                            onClick = { onUpdateClip { it.copy(qualityPreset = preset.name) } },
                            label = { Text(preset.label) }
                        )
                    }
                }

                Text("Target Output Resolution (Honest Source Scaling)", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResolutionOption.entries.forEach { res ->
                        FilterChip(
                            selected = clip.resolution == res.name,
                            onClick = { onUpdateClip { it.copy(resolution = res.name) } },
                            label = { Text(res.label) }
                        )
                    }
                }

                EnhancementSlider("Brightness", clip.brightness, -0.35f..0.35f) { v -> onUpdateClip { it.copy(brightness = v) } }
                EnhancementSlider("Contrast", clip.contrast, 0.7f..1.5f) { v -> onUpdateClip { it.copy(contrast = v) } }
                EnhancementSlider("Saturation", clip.saturation, 0.5f..1.6f) { v -> onUpdateClip { it.copy(saturation = v) } }
                EnhancementSlider("Warmth / White Balance", clip.warmth, -0.5f..0.5f) { v -> onUpdateClip { it.copy(warmth = v) } }
                EnhancementSlider("Sharpness", clip.sharpness, 0f..1f) { v -> onUpdateClip { it.copy(sharpness = v) } }
                EnhancementSlider("Noise Reduction", clip.noiseReduction, 0f..1f) { v -> onUpdateClip { it.copy(noiseReduction = v) } }

                EnhancementToggle("Audio Loudness Normalization", clip.audioNormalize) { b -> onUpdateClip { it.copy(audioNormalize = b) } }
                EnhancementToggle("Video Stabilization", clip.stabilization) { b -> onUpdateClip { it.copy(stabilization = b) } }
                EnhancementToggle("AI Upscaling & Detail Restoration ${if (!isPro) "(PRO)" else ""}", clip.aiUpscale) { b ->
                    onUpdateClip { it.copy(aiUpscale = b, detailRestoration = b) }
                }
                EnhancementToggle("Low-Light Boost & De-artifact", clip.lowLightBoost) { b ->
                    onUpdateClip { it.copy(lowLightBoost = b, deartifact = b) }
                }
                EnhancementToggle("Frame Interpolation (60 FPS)", clip.frameInterpolation) { b ->
                    onUpdateClip { it.copy(frameInterpolation = b, fps = if (b) 60 else 30) }
                }
            }
        }
    }
}

@Composable
private fun EnhancementSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            Text(String.format("%.2f", value), style = MaterialTheme.typography.labelSmall, color = CyanPulse)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun EnhancementToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SubtitleEditorScreen(
    clip: GeneratedClipEntity?,
    cues: List<SubtitleCueEntity>,
    onUpdateClip: ((GeneratedClipEntity) -> GeneratedClipEntity) -> Unit,
    onUpdateCue: (SubtitleCueEntity) -> Unit,
    onTranslate: (String, String) -> Unit,
    onBack: () -> Unit
) {
    val languages = listOf("English", "Spanish", "French", "German", "Hindi", "Japanese")

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Subtitle Engine & Editor") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                ClipPreviewStage(
                    clip = clip,
                    cues = cues,
                    playheadMs = cues.firstOrNull()?.startMs ?: clip.startMs,
                    isPlaying = false,
                    showTrackingReticle = false
                )

                Text("Subtitle Style Presets", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubtitleStylePreset.entries.forEach { style ->
                        FilterChip(
                            selected = clip.subtitleStyle == style.name,
                            onClick = {
                                onUpdateClip {
                                    it.copy(
                                        subtitleStyle = style.name,
                                        subtitleFont = style.defaultFont,
                                        subtitleFontSizeSp = style.defaultSizeSp,
                                        subtitleColorHex = style.defaultColorHex,
                                        highlightColorHex = style.defaultHighlightHex,
                                        subtitleBgOpacity = style.defaultBgOpacity
                                    )
                                }
                            },
                            label = { Text(style.label) }
                        )
                    }
                }

                EnhancementSlider("Font Size (${clip.subtitleFontSizeSp}sp)", clip.subtitleFontSizeSp.toFloat(), 14f..32f) { v ->
                    onUpdateClip { it.copy(subtitleFontSizeSp = v.toInt()) }
                }
                EnhancementSlider("Background Opacity", clip.subtitleBgOpacity, 0f..0.9f) { v ->
                    onUpdateClip { it.copy(subtitleBgOpacity = v) }
                }
                EnhancementSlider("Safe-Area Bottom Offset (${clip.safeAreaBottomDp}dp)", clip.safeAreaBottomDp.toFloat(), 24f..140f) { v ->
                    onUpdateClip { it.copy(safeAreaBottomDp = v.toInt()) }
                }

                Text("Position", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("BOTTOM_SAFE" to "Bottom Safe", "CENTER" to "Center", "TOP_SAFE" to "Top Safe").forEach { (key, label) ->
                        FilterChip(
                            selected = clip.subtitlePosition == key,
                            onClick = { onUpdateClip { it.copy(subtitlePosition = key) } },
                            label = { Text(label) }
                        )
                    }
                }

                Text("Translate Captions (${clip.translatedLanguage})", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    languages.forEach { lang ->
                        FilterChip(
                            selected = clip.translatedLanguage == lang,
                            onClick = { onTranslate(clip.id, lang) },
                            label = { Text(lang) }
                        )
                    }
                }

                Text("Edit Cues & Timestamps (${cues.size})", style = MaterialTheme.typography.titleMedium)
                cues.forEach { cue ->
                    var draftText by remember(cue.id, cue.text) { mutableStateOf(cue.text) }
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(
                                    "${formatTimestampMs(cue.startMs)} → ${formatTimestampMs(cue.endMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanPulse
                                )
                                Text(cue.speaker, style = MaterialTheme.typography.labelSmall)
                            }
                            OutlinedTextField(
                                value = draftText,
                                onValueChange = {
                                    draftText = it
                                    onUpdateCue(cue.copy(text = it))
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}
