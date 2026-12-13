package com.example.ui.components

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposeColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.data.local.GeneratedClipEntity
import com.example.data.local.SubtitleCueEntity
import com.example.domain.AspectRatioOption
import com.example.domain.FramingMode
import com.example.domain.formatTimestampMs
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.CyanPulse
import com.example.ui.theme.MonoFontFamily

@Composable
fun AiSampleNoticeBanner(
    isSample: Boolean,
    modifier: Modifier = Modifier
) {
    if (!isSample) return
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Sample AI Notice",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Sample AI Mode: Live Gemini intelligence requires Firebase AI Logic or a connected ClipForge backend server.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ProBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = CreatorGold.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, CreatorGold.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.WorkspacePremium,
                contentDescription = "Pro feature",
                tint = CreatorGold,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "PRO",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = CreatorGold
            )
        }
    }
}

@Composable
fun ScoreRingBadge(
    score: Int,
    modifier: Modifier = Modifier,
    sizeDp: Int = 48
) {
    val ringColor = when {
        score >= 90 -> CyanPulse
        score >= 80 -> MaterialTheme.colorScheme.primary
        else -> CreatorGold
    }
    Box(
        modifier = modifier.size(sizeDp.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawArc(
                color = ringColor.copy(alpha = 0.2f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = (score.coerceIn(0, 100) / 100f) * 360f,
                useCenter = false,
                style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$score",
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun StatusPill(label: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            androidx.compose.material3.TextButton(onClick = onAction) {
                Text(actionLabel, color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

fun buildEnhancementColorFilter(clip: GeneratedClipEntity, applyEnhancements: Boolean): ColorFilter? {
    if (!applyEnhancements) return null
    val matrix = ColorMatrix()
    // Saturation
    val satMatrix = ColorMatrix().apply { setSaturation(clip.saturation.coerceIn(0.2f, 2.0f)) }
    matrix.postConcat(satMatrix)
    // Brightness & Contrast
    val c = clip.contrast.coerceIn(0.5f, 1.8f)
    val b = (clip.brightness * 120f) + (if (clip.lowLightBoost) 18f else 0f)
    val translate = (1f - c) * 128f + b
    val warmthShift = clip.warmth * 24f
    val bcMatrix = ColorMatrix(
        floatArrayOf(
            c, 0f, 0f, 0f, translate + warmthShift,
            0f, c, 0f, 0f, translate,
            0f, 0f, c, 0f, translate - warmthShift,
            0f, 0f, 0f, 1f, 0f
        )
    )
    matrix.postConcat(bcMatrix)
    return ColorMatrixColorFilter(matrix).asComposeColorFilter()
}

@Composable
fun ClipPreviewStage(
    clip: GeneratedClipEntity,
    cues: List<SubtitleCueEntity>,
    playheadMs: Long,
    isPlaying: Boolean,
    showBeforeAfterSplit: Boolean = false,
    showTrackingReticle: Boolean = true,
    onPlayerPositionChanged: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val aspect = AspectRatioOption.entries.firstOrNull { it.name == clip.aspectRatio }
        ?: AspectRatioOption.VERTICAL_9_16
    val framing = FramingMode.entries.firstOrNull { it.name == clip.framingMode }
        ?: FramingMode.ACTIVE_SPEAKER

    val pulseTransition = rememberInfiniteTransition(label = "tracking_pulse")
    val reticleAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "reticle_alpha"
    )

    val activeCue = remember(cues, playheadMs) {
        cues.firstOrNull { playheadMs in it.startMs..it.endMs }
            ?: cues.firstOrNull()
    }

    val colorFilter = remember(
        clip.brightness, clip.contrast, clip.saturation, clip.warmth, clip.lowLightBoost
    ) {
        buildEnhancementColorFilter(clip, true)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color(0xFF06080E), MaterialTheme.shapes.large)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (aspect == AspectRatioOption.VERTICAL_9_16) {
                        Modifier.height(340.dp).aspectRatio(9f / 16f)
                    } else if (aspect == AspectRatioOption.SQUARE_1_1) {
                        Modifier.height(290.dp).aspectRatio(1f)
                    } else {
                        Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                    }
                )
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0E1320))
                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
        ) {
            // Video player for authorized local / backend video URIs
            if (!clip.sourceVideoUri.isNullOrBlank()) {
                val exoPlayer = remember(clip.sourceVideoUri) {
                    ExoPlayer.Builder(context).build().apply {
                        setMediaItem(MediaItem.fromUri(Uri.parse(clip.sourceVideoUri)))
                        prepare()
                        seekTo(clip.startMs)
                    }
                }
                LaunchedEffect(isPlaying) {
                    if (isPlaying) exoPlayer.play() else exoPlayer.pause()
                }
                LaunchedEffect(playheadMs) {
                    if (!isPlaying && kotlin.math.abs(exoPlayer.currentPosition - playheadMs) > 350L) {
                        exoPlayer.seekTo(playheadMs)
                    }
                }
                DisposableEffect(exoPlayer) {
                    val listener = object : Player.Listener {
                        override fun onIsPlayingChanged(playing: Boolean) {
                            onPlayerPositionChanged(exoPlayer.currentPosition)
                        }
                    }
                    exoPlayer.addListener(listener)
                    onDispose {
                        exoPlayer.removeListener(listener)
                        exoPlayer.release()
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!clip.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = clip.thumbnailUrl,
                    contentDescription = clip.title,
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1A2236), Color(0xFF0B0E17))
                            )
                        )
                )
            }

            // Full canvas coverage gradient for legibility
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.25f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )

            // Face tracking reticle & framing visualization
            if (showTrackingReticle) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * clip.manualCropX.coerceIn(0.15f, 0.85f)
                    val cy = size.height * clip.manualCropY.coerceIn(0.18f, 0.75f)
                    val boxW = (size.width * 0.44f / clip.zoomScale).coerceIn(48f, size.width * 0.8f)
                    val boxH = (size.height * 0.30f / clip.zoomScale).coerceIn(48f, size.height * 0.6f)
                    val left = (cx - boxW / 2f).coerceIn(8f, size.width - boxW - 8f)
                    val top = (cy - boxH / 2f).coerceIn(8f, size.height - boxH - 8f)

                    if (framing == FramingMode.TWO_PERSON_SPLIT) {
                        drawLine(
                            color = CyanPulse.copy(alpha = 0.8f),
                            start = Offset(0f, size.height / 2f),
                            end = Offset(size.width, size.height / 2f),
                            strokeWidth = 2.dp.toPx()
                        )
                    } else {
                        drawRect(
                            color = CyanPulse.copy(alpha = reticleAlpha),
                            topLeft = Offset(left, top),
                            size = Size(boxW, boxH),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }

                    if (showBeforeAfterSplit) {
                        drawLine(
                            color = Color.White,
                            start = Offset(size.width / 2f, 0f),
                            end = Offset(size.width / 2f, size.height),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                }
            }

            // Top studio status badges
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.CenterFocusStrong,
                            contentDescription = null,
                            tint = CyanPulse,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${aspect.label} · ${framing.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = formatTimestampMs(playheadMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanPulse,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (showBeforeAfterSplit) {
                Row(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(color = Color.Black.copy(alpha = 0.7f), shape = RoundedCornerShape(6.dp)) {
                        Text("BEFORE", style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    Surface(color = CyanPulse.copy(alpha = 0.85f), shape = RoundedCornerShape(6.dp)) {
                        Text("AFTER", style = MaterialTheme.typography.labelSmall, color = Color.Black, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }

            // Live Subtitle Overlay
            if (activeCue != null) {
                val bgAlpha = clip.subtitleBgOpacity.coerceIn(0f, 0.9f)
                val parsedTextColor = runCatching { Color(android.graphics.Color.parseColor(clip.subtitleColorHex)) }
                    .getOrDefault(Color.White)
                val parsedHighlight = runCatching { Color(android.graphics.Color.parseColor(clip.highlightColorHex)) }
                    .getOrDefault(CyanPulse)

                val bottomPad = when (clip.subtitlePosition) {
                    "TOP_SAFE" -> 200.dp
                    "CENTER" -> 115.dp
                    else -> (clip.safeAreaBottomDp / 3).coerceIn(14, 48).dp
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp)
                        .padding(bottom = bottomPad)
                        .background(
                            color = Color.Black.copy(alpha = bgAlpha),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = activeCue.text,
                        color = if (clip.subtitleStyle == "VIRAL_SHORTS" || clip.subtitleStyle == "KARAOKE") parsedHighlight else parsedTextColor,
                        fontSize = (clip.subtitleFontSizeSp * 0.75f).coerceIn(12f, 20f).sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = ((clip.subtitleFontSizeSp * 0.75f) * clip.subtitleLineSpacing).sp
                    )
                }
            }
        }
    }
}
