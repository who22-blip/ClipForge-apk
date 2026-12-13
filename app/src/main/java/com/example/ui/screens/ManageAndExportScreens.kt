package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ExportRecordEntity
import com.example.data.local.GeneratedClipEntity
import com.example.data.local.ProcessingJobEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.UserSessionState
import com.example.domain.AspectRatioOption
import com.example.domain.ExportOutcome
import com.example.domain.QualityPreset
import com.example.domain.ResolutionOption
import com.example.domain.ThemePreference
import com.example.domain.UserPlan
import com.example.domain.VideoCodecOption
import com.example.ui.components.ProBadge
import com.example.ui.components.StatusPill
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.CrimsonSpark
import com.example.ui.theme.CyanPulse

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportScreen(
    clip: GeneratedClipEntity?,
    projectClips: List<GeneratedClipEntity>,
    lastOutcome: ExportOutcome?,
    exports: List<ExportRecordEntity>,
    onUpdateClip: ((GeneratedClipEntity) -> GeneratedClipEntity) -> Unit,
    onExportClip: (String, String) -> Unit,
    onExportZip: (List<GeneratedClipEntity>) -> Unit,
    onBuildShareIntent: (ExportOutcome) -> Intent,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copiedBanner by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Export & Publish") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        if (clip == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Select a clip to export.") }
        } else {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(clip.title, style = MaterialTheme.typography.headlineSmall)

                Text("Resolution & Aspect", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ResolutionOption.entries.forEach { res ->
                        FilterChip(
                            selected = clip.resolution == res.name,
                            onClick = { onUpdateClip { it.copy(resolution = res.name) } },
                            label = { Text(res.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AspectRatioOption.entries.forEach { aspect ->
                        FilterChip(
                            selected = clip.aspectRatio == aspect.name,
                            onClick = { onUpdateClip { it.copy(aspectRatio = aspect.name) } },
                            label = { Text(aspect.label) }
                        )
                    }
                }

                Text("FPS, Bitrate & Codec", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(24, 30, 60).forEach { fps ->
                        FilterChip(
                            selected = clip.fps == fps,
                            onClick = { onUpdateClip { it.copy(fps = fps) } },
                            label = { Text("$fps FPS") }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoCodecOption.entries.forEach { codec ->
                        FilterChip(
                            selected = clip.codec == codec.name,
                            onClick = { onUpdateClip { it.copy(codec = codec.name) } },
                            label = { Text(codec.label) }
                        )
                    }
                }

                Button(
                    onClick = { onExportClip(clip.id, "MP4") },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("export_mp4_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Export MP4 (${clip.resolution.removePrefix("P")}p · ${clip.fps}fps)")
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onExportClip(clip.id, "SRT") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("export_srt_button")
                    ) {
                        Icon(Icons.Filled.Subtitles, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export SRT")
                    }
                    OutlinedButton(
                        onClick = { onExportClip(clip.id, "VTT") },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("export_vtt_button")
                    ) {
                        Icon(Icons.Filled.Subtitles, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export VTT")
                    }
                }

                if (projectClips.isNotEmpty()) {
                    OutlinedButton(
                        onClick = { onExportZip(projectClips) },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("Download All ${projectClips.size} Project Clips as ZIP")
                    }
                }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString("${clip.title}\n\n${clip.description}"))
                        copiedBanner = true
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (copiedBanner) "Title & Description Copied!" else "Copy Clip Title & Description")
                }

                if (lastOutcome != null) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, CyanPulse.copy(alpha = 0.5f))
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Latest Export Ready: ${lastOutcome.fileName}", style = MaterialTheme.typography.titleSmall)
                            Text(lastOutcome.note, style = MaterialTheme.typography.bodySmall)
                            Button(
                                onClick = {
                                    context.startActivity(onBuildShareIntent(lastOutcome))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Share via Android Share Sheet")
                            }
                        }
                    }
                }

                if (exports.isNotEmpty()) {
                    Text("Export History (${exports.size})", style = MaterialTheme.typography.titleMedium)
                    exports.take(5).forEach { rec ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(rec.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${rec.format} · ${rec.sizeBytes / 1024} KB", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(label = rec.format, color = CyanPulse)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectHistoryScreen(
    projects: List<ProjectEntity>,
    onOpenProject: (ProjectEntity) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onRetryProject: (String) -> Unit,
    onCreateNew: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ProjectEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

    val filtered = projects.filter {
        query.isBlank() || it.title.contains(query, ignoreCase = true) || it.channelName.contains(query, ignoreCase = true)
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Project History (${projects.size})") },
            actions = {
                TextButton(onClick = onCreateNew) { Text("+ New") }
            }
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search projects or channels...") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
        )

        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("No projects match", style = MaterialTheme.typography.titleMedium)
                    Button(onClick = onCreateNew) { Text("Create First Project") }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered, key = { it.id }) { project ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenProject(project) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(project.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${project.channelName} · ${project.durationSeconds}s · ${project.sourceType}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = project.status,
                                    color = if (project.status == "FAILED") CrimsonSpark else CyanPulse
                                )
                            }
                            Text(project.statusMessage, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onOpenProject(project) }, modifier = Modifier.weight(1f)) {
                                    Text("Resume")
                                }
                                if (project.status == "FAILED") {
                                    OutlinedButton(onClick = { onRetryProject(project.id) }) {
                                        Text("Retry")
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        renameTarget = project
                                        renameText = project.title
                                    }
                                ) {
                                    Icon(Icons.Filled.DriveFileRenameOutline, contentDescription = "Rename project")
                                }
                                IconButton(onClick = { onDeleteProject(project.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (renameTarget != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameProject(renameTarget!!.id, renameText)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsAndProfileScreen(
    session: UserSessionState,
    isStandaloneSettings: Boolean,
    onSetTheme: (ThemePreference) -> Unit,
    onSetDefaultAspect: (AspectRatioOption) -> Unit,
    onSetDefaultQuality: (QualityPreset) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onTestBackend: (String) -> Unit,
    onOpenSubscription: () -> Unit,
    onOpenNotifications: () -> Unit,
    onSignOut: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    var serverUrl by remember(session.backendBaseUrl) { mutableStateOf(session.backendBaseUrl) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text(if (isStandaloneSettings) "Studio Settings" else "Creator Profile & Settings") },
            navigationIcon = {
                if (onBack != null) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            }
        )
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(session.userName, style = MaterialTheme.typography.titleLarge)
                        Text(session.userEmail.ifBlank { "Local Studio Account" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (session.plan == UserPlan.PRO) ProBadge() else StatusPill("FREE PLAN", CyanPulse)
                }
            }

            Button(
                onClick = onOpenSubscription,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Filled.WorkspacePremium, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (session.plan == UserPlan.PRO) "Manage Pro Subscription" else "Upgrade to ClipForge Pro")
            }

            OutlinedButton(
                onClick = onOpenNotifications,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Filled.Notifications, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("View Processing Notifications")
            }

            Text("Appearance Theme", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemePreference.entries.forEach { pref ->
                    FilterChip(
                        selected = session.themePreference == pref,
                        onClick = { onSetTheme(pref) },
                        label = { Text(pref.label) }
                    )
                }
            }

            Text("Default Aspect & Quality", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AspectRatioOption.entries.forEach { aspect ->
                    FilterChip(
                        selected = session.defaultAspectRatio == aspect,
                        onClick = { onSetDefaultAspect(aspect) },
                        label = { Text(aspect.label) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QualityPreset.entries.forEach { q ->
                    FilterChip(
                        selected = session.defaultQualityPreset == q,
                        onClick = { onSetDefaultQuality(q) },
                        label = { Text(q.label) }
                    )
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Job Completion Notifications", style = MaterialTheme.typography.titleSmall)
                Switch(checked = session.notificationsEnabled, onCheckedChange = onSetNotifications)
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("FastAPI Backend Connection", style = MaterialTheme.typography.titleSmall)
                        StatusPill(
                            label = if (session.backendConnected) "CONNECTED" else "OFFLINE / LOCAL",
                            color = if (session.backendConnected) CyanPulse else CreatorGold
                        )
                    }
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("Server Base URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { onTestBackend(serverUrl) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Test Backend Health")
                    }
                }
            }

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionScreen(
    session: UserSessionState,
    onSelectPlan: (UserPlan) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("ClipForge Plans") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PlanCard(
                title = "Free Creator",
                price = "$0 / month",
                active = session.plan == UserPlan.FREE,
                features = listOf(
                    "30 processing minutes / month",
                    "Up to 3 clips per video",
                    "Standard 720p quality & basic subtitles",
                    "Single-person face tracking"
                ),
                onSelect = { onSelectPlan(UserPlan.FREE) }
            )

            PlanCard(
                title = "Pro Studio",
                price = "$19 / month",
                active = session.plan == UserPlan.PRO,
                isHighlighted = true,
                features = listOf(
                    "600 processing minutes / month",
                    "Batch generate up to 15 clips per video",
                    "Two-Person Split Screen & Group Framing",
                    "High/Ultra enhancement + 1080p/4K + H.265 export",
                    "Karaoke, Cinematic & Keyword Highlight captions"
                ),
                onSelect = { onSelectPlan(UserPlan.PRO) }
            )
        }
    }
}

@Composable
private fun PlanCard(
    title: String,
    price: String,
    active: Boolean,
    isHighlighted: Boolean = false,
    features: List<String>,
    onSelect: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (isHighlighted) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.surfaceContainerLow
        ),
        border = BorderStroke(1.5.dp, if (active) CyanPulse else MaterialTheme.colorScheme.outline)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(title, style = MaterialTheme.typography.headlineSmall)
                    Text(price, style = MaterialTheme.typography.titleMedium, color = if (isHighlighted) CreatorGold else CyanPulse)
                }
                if (active) StatusPill("ACTIVE", CyanPulse)
            }
            features.forEach { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = CyanPulse, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(f, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Button(
                onClick = onSelect,
                enabled = !active,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (active) "Current Plan" else "Activate $title")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProcessingNotificationsScreen(
    jobs: List<ProcessingJobEntity>,
    onMarkAllRead: () -> Unit,
    onClearCompleted: () -> Unit,
    onOpenProject: (String) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopAppBar(
            title = { Text("Processing Jobs & Alerts") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                TextButton(onClick = onMarkAllRead) { Text("Mark Read") }
                TextButton(onClick = onClearCompleted) { Text("Clear") }
            }
        )
        if (jobs.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No background jobs recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(jobs, key = { it.id }) { job ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenProject(job.projectId) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, if (!job.isRead) CyanPulse.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(job.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                StatusPill(job.status, if (job.status == "FAILED") CrimsonSpark else CyanPulse)
                            }
                            LinearProgressIndicator(progress = { job.progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                            Text(job.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
