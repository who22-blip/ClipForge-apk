package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.GeneratedClipEntity
import com.example.data.local.ProcessingJobEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.UserSessionState
import com.example.domain.AnalysisConfig
import com.example.domain.AspectRatioOption
import com.example.domain.DurationPreset
import com.example.domain.FramingMode
import com.example.domain.ProjectStatus
import com.example.domain.QualityPreset
import com.example.domain.SubtitleStylePreset
import com.example.domain.UserPlan
import com.example.domain.YouTubeValidationResult
import com.example.domain.formatTimestampMs
import com.example.ui.components.AiSampleNoticeBanner
import com.example.ui.components.ProBadge
import com.example.ui.components.ScoreRingBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.CrimsonSpark
import com.example.ui.theme.CyanPulse
import com.example.ui.viewmodel.AsyncUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    session: UserSessionState,
    urlInput: String,
    projects: List<ProjectEntity>,
    clips: List<GeneratedClipEntity>,
    jobs: List<ProcessingJobEntity>,
    unreadJobs: Int,
    onUrlChanged: (String) -> Unit,
    onAnalyzeClick: () -> Unit,
    onOpenUrlInput: () -> Unit,
    onPickLocalVideo: (Uri) -> Unit,
    onOpenProject: (ProjectEntity) -> Unit,
    onOpenClip: (GeneratedClipEntity) -> Unit,
    onOpenProjectsTab: () -> Unit,
    onOpenClipsTab: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSubscription: () -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickLocalVideo(uri) }

    val activeJobs = jobs.filter { it.status == "RUNNING" || it.status == "PENDING" }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.app_icon_logo),
                        contentDescription = "ClipForge Logo",
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "ClipForge",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Hello, ${session.userName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadJobs > 0) {
                                    Badge { Text("$unreadJobs") }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Notifications, contentDescription = "Processing notifications")
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings")
                    }
                }
            }
        }

        // Hero Studio Banner + Paste YouTube URL
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_hero_studio),
                            contentDescription = "ClipForge AI Studio Banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(16.dp)
                        ) {
                            StatusPill(label = "YOUTUBE + LIVE + DEVICE STUDIO", color = CyanPulse)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "Convert Long Videos into Engaging Shorts",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                    }

                    Column(modifier = Modifier.padding(16.dp)) {
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = onUrlChanged,
                            placeholder = { Text("Paste YouTube URL (watch?v=, youtu.be/, live/)") },
                            leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_youtube_url_input")
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (urlInput.isBlank()) onOpenUrlInput() else onAnalyzeClick()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_analyze_button")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Analyze Video")
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("home_import_video_button")
                            ) {
                                Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Import")
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions Row (AI Clipping, Live Stream, Storage Usage)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenUrlInput() }
                        .testTag("quick_ai_clipping_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = CrimsonSpark)
                        Spacer(Modifier.height(8.dp))
                        Text("AI Clipping", style = MaterialTheme.typography.titleMedium)
                        Text("Auto hooks & 9:16 crop", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            onUrlChanged("https://www.youtube.com/live/jfKfPfyJRdk")
                            onOpenUrlInput()
                        }
                        .testTag("quick_live_processing_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Icon(Icons.Filled.SmartDisplay, contentDescription = null, tint = CyanPulse)
                        Spacer(Modifier.height(8.dp))
                        Text("Live URL Ready", style = MaterialTheme.typography.titleMedium)
                        Text("Validate live streams", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Storage & Usage Quota Card
        item {
            val limit = session.plan.monthlyMinutesLimit
            val used = session.monthlyMinutesUsed.coerceAtMost(limit)
            val ratio = (used.toFloat() / limit.coerceAtLeast(1)).coerceIn(0f, 1f)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Monthly Studio Usage (${session.plan.label})", style = MaterialTheme.typography.titleMedium)
                        Text("$used / $limit min", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${projects.size} projects · ${clips.size} clips · ${session.monthlyExportsUsed} exports this month",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Active Background Processing Jobs
        if (activeJobs.isNotEmpty()) {
            item {
                SectionHeader("Processing Jobs", "View all", onOpenNotifications)
                Spacer(Modifier.height(8.dp))
                activeJobs.take(2).forEach { job ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(Modifier.padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(job.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${(job.progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = CyanPulse)
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(progress = { job.progress }, modifier = Modifier.fillMaxWidth())
                            Spacer(Modifier.height(4.dp))
                            Text(job.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // Recent Projects
        item {
            SectionHeader("Recent Projects", "See all", onOpenProjectsTab)
        }
        if (projects.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_empty_clips),
                            contentDescription = "No projects yet",
                            modifier = Modifier.size(64.dp).clip(MaterialTheme.shapes.small),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text("No projects yet", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Paste a YouTube link above or import a device video to start your first AI short.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            items(projects.take(3), key = { it.id }) { project ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenProject(project) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!project.thumbnailUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = project.thumbnailUrl,
                                contentDescription = project.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(width = 88.dp, height = 56.dp).clip(MaterialTheme.shapes.small)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(width = 88.dp, height = 56.dp)
                                    .clip(MaterialTheme.shapes.small)
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.VideoLibrary, contentDescription = null, tint = CyanPulse)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(project.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(project.channelName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            StatusPill(label = project.status, color = CyanPulse)
                        }
                    }
                }
            }
        }

        // Generated Clips strip
        if (clips.isNotEmpty()) {
            item {
                SectionHeader("Generated Clips", "Library", onOpenClipsTab)
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(clips.take(6), key = { it.id }) { clip ->
                        Card(
                            modifier = Modifier
                                .width(176.dp)
                                .clickable { onOpenClip(clip) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    ScoreRingBadge(score = clip.scoreOverall, sizeDp = 40)
                                    StatusPill(label = "${clip.durationSec}s", color = CrimsonSpark)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(clip.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                Text(clip.aspectRatio.replace("_", " "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Upgrade to Pro Banner
        if (session.plan == UserPlan.FREE) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenSubscription() }
                        .testTag("home_upgrade_pro_card"),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)),
                    border = BorderStroke(1.dp, CreatorGold.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = CreatorGold, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Upgrade to ClipForge Pro", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            Text("Batch clip generation, 2-person split screen, 4K & AI enhancement.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        ProBadge()
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouTubeUrlInputScreen(
    urlInput: String,
    validationState: AsyncUiState<YouTubeValidationResult>,
    onUrlChanged: (String) -> Unit,
    onValidate: () -> Unit,
    onPickLocalVideo: (Uri) -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickLocalVideo(uri) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = { Text("YouTube Source Input") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Paste a supported YouTube URL",
                style = MaterialTheme.typography.headlineSmall
            )
            OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlChanged,
                label = { Text("YouTube Video or Live URL") },
                placeholder = { Text("https://www.youtube.com/watch?v=...") },
                trailingIcon = {
                    IconButton(
                        onClick = {
                            clipboard.getText()?.text?.let { onUrlChanged(it) }
                        }
                    ) {
                        Icon(Icons.Filled.ContentPaste, contentDescription = "Paste from clipboard")
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("url_screen_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = false,
                    onClick = { onUrlChanged("https://www.youtube.com/watch?v=dQw4w9WgXcQ") },
                    label = { Text("watch?v=") }
                )
                FilterChip(
                    selected = false,
                    onClick = { onUrlChanged("https://youtu.be/aqz-KE-bpKQ") },
                    label = { Text("youtu.be/") }
                )
                FilterChip(
                    selected = false,
                    onClick = { onUrlChanged("https://www.youtube.com/live/jfKfPfyJRdk") },
                    label = { Text("live/") }
                )
            }

            if (validationState is AsyncUiState.Error) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(8.dp))
                        Text(validationState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }

            Button(
                onClick = onValidate,
                enabled = validationState !is AsyncUiState.Loading && urlInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("url_validate_button")
            ) {
                if (validationState is AsyncUiState.Loading) {
                    CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                } else {
                    Text("Validate & Preview Source")
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Info, contentDescription = null, tint = CyanPulse)
                        Spacer(Modifier.width(8.dp))
                        Text("Authorized Source & DRM Compliance", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "ClipForge fetches official metadata via YouTube oEmbed and never bypasses YouTube DRM or download restrictions. To run on-device ML Kit face tracking and MP4 export directly on your phone, import an authorized video file below or connect your ClipForge backend server.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("url_import_device_video")
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Import Authorized Device Video")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcePreviewScreen(
    validation: YouTubeValidationResult?,
    pendingLocalVideoUri: Uri?,
    onAttachLocalVideo: (Uri) -> Unit,
    onContinueToConfig: () -> Unit,
    onBack: () -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onAttachLocalVideo(uri) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Source Preview") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        if (validation == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No validated source selected.")
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 620.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!validation.thumbnailUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = validation.thumbnailUrl,
                        contentDescription = validation.title ?: "Video thumbnail",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(MaterialTheme.shapes.large)
                    )
                }
                Text(
                    text = validation.title ?: "Authorized Video Source",
                    style = MaterialTheme.typography.headlineSmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(
                        label = validation.channelName ?: "Creator",
                        color = CyanPulse
                    )
                    StatusPill(
                        label = if (pendingLocalVideoUri != null) "LOCAL VIDEO ATTACHED" else validation.accessibilityStatus,
                        color = if (pendingLocalVideoUri != null) CyanPulse else CreatorGold
                    )
                }

                if (validation.width != null && validation.height != null) {
                    Text(
                        text = "Source frame: ${validation.width}×${validation.height} · ${if (validation.isLiveUrl) "Live Stream URL" else "VOD"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Source Access Status", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = validation.legalNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.VideoLibrary, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (pendingLocalVideoUri != null) "Replace Attached Video File" else "Attach Authorized Video File (Optional)")
                        }
                    }
                }

                Button(
                    onClick = onContinueToConfig,
                    modifier = Modifier.fillMaxWidth().height(54.dp).testTag("source_preview_continue")
                ) {
                    Text("Configure AI Processing")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProcessingConfigScreen(
    project: ProjectEntity?,
    config: AnalysisConfig,
    isPro: Boolean,
    onUpdateConfig: ((AnalysisConfig) -> AnalysisConfig) -> Unit,
    onStartAnalysis: () -> Unit,
    onBack: () -> Unit
) {
    var customSlider by remember(config.targetDurationSec) { mutableFloatStateOf(config.targetDurationSec.toFloat()) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Processing Configuration") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            if (project != null) {
                Text(project.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }

            // Duration Presets
            Text("Clip Duration Preset (${config.targetDurationSec}s)", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DurationPreset.entries.forEach { preset ->
                    val selected = preset.seconds == config.targetDurationSec ||
                        (preset == DurationPreset.CUSTOM && DurationPreset.entries.none { it.seconds == config.targetDurationSec })
                    FilterChip(
                        selected = selected,
                        onClick = {
                            val sec = preset.seconds ?: customSlider.toInt()
                            customSlider = sec.toFloat()
                            onUpdateConfig { it.copy(targetDurationSec = sec) }
                        },
                        label = { Text(preset.label) }
                    )
                }
            }
            Slider(
                value = customSlider,
                onValueChange = {
                    customSlider = it
                    onUpdateConfig { cfg -> cfg.copy(targetDurationSec = it.toInt()) }
                },
                valueRange = 15f..120f
            )

            // Aspect Ratio
            Text("Target Aspect Ratio", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AspectRatioOption.entries.forEach { aspect ->
                    FilterChip(
                        selected = config.aspectRatio == aspect,
                        onClick = { onUpdateConfig { it.copy(aspectRatio = aspect) } },
                        label = { Text(aspect.label) }
                    )
                }
            }

            // Framing Mode
            Text("Face Tracking & Reframing Mode", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FramingMode.entries.forEach { mode ->
                    FilterChip(
                        selected = config.framingMode == mode,
                        onClick = { onUpdateConfig { it.copy(framingMode = mode) } },
                        label = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(mode.label)
                                if (mode.isPro && !isPro) {
                                    Spacer(Modifier.width(4.dp))
                                    Text("PRO", style = MaterialTheme.typography.labelSmall, color = CreatorGold)
                                }
                            }
                        }
                    )
                }
            }

            // Quality Preset & Subtitle Style
            Text("Quality Preset", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QualityPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = config.qualityPreset == preset,
                        onClick = { onUpdateConfig { it.copy(qualityPreset = preset) } },
                        label = { Text(preset.label) }
                    )
                }
            }

            Text("Subtitle Style", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SubtitleStylePreset.entries.forEach { style ->
                    FilterChip(
                        selected = config.subtitleStyle == style,
                        onClick = { onUpdateConfig { it.copy(subtitleStyle = style) } },
                        label = { Text(style.label) }
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Avoid mid-sentence cuts", style = MaterialTheme.typography.titleSmall)
                    Text("Snaps boundaries to complete thoughts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(
                    checked = config.avoidMidSentenceCuts,
                    onCheckedChange = { checked -> onUpdateConfig { it.copy(avoidMidSentenceCuts = checked) } }
                )
            }

            Button(
                onClick = onStartAnalysis,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("config_start_analysis_button")
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Start AI Clip Analysis")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisProgressScreen(
    project: ProjectEntity?,
    onRetry: () -> Unit,
    onCancel: () -> Unit
) {
    val status = ProjectStatus.entries.firstOrNull { it.name == project?.status } ?: ProjectStatus.ANALYZING
    val stages = listOf(
        "Validating source accessibility" to 0.15f,
        "Extracting speech transcript & speakers" to 0.45f,
        "Detecting hooks, humor & complete stories" to 0.75f,
        "Scoring & ranking clip candidates" to 1.0f
    )

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("AI Analysis Pipeline") },
            navigationIcon = {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .align(Alignment.CenterHorizontally)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            AiSampleNoticeBanner(isSample = project?.isAiSample ?: true)

            Spacer(Modifier.height(12.dp))
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(120.dp)) {
                CircularProgressIndicator(
                    progress = { (project?.progress ?: 0.35f).coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 8.dp
                )
                Text(
                    text = "${((project?.progress ?: 0.35f) * 100).toInt()}%",
                    style = MaterialTheme.typography.headlineSmall
                )
            }

            Text(
                text = project?.statusMessage ?: "Analyzing conversation flow...",
                style = MaterialTheme.typography.titleMedium
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                stages.forEach { (label, threshold) ->
                    val done = (project?.progress ?: 0f) >= threshold
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (done) Icons.Filled.CheckCircle else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = if (done) CyanPulse else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = label,
                            color = if (done) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (status == ProjectStatus.FAILED) {
                Text(
                    text = project?.errorMessage ?: "Processing interrupted",
                    color = MaterialTheme.colorScheme.error
                )
                Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                    Text("Retry Analysis")
                }
            } else {
                OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                    Text("Cancel & Return")
                }
            }
        }
    }
}
