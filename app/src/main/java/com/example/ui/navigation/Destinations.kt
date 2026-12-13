package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesomeMotion
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector

object AppRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val AUTH = "auth"
    const val HOME = "home"
    const val PROJECTS = "projects"
    const val CLIPS = "clips"
    const val EDITOR_TAB = "editor_tab"
    const val PROFILE = "profile"

    const val URL_INPUT = "url_input"
    const val SOURCE_PREVIEW = "source_preview"
    const val PROCESSING_CONFIG = "processing_config/{projectId}"
    const val ANALYSIS_PROGRESS = "analysis_progress/{projectId}"
    const val MOMENTS_RESULTS = "moments_results/{projectId}"
    const val CLIP_RESULTS = "clip_results/{projectId}"
    const val VIDEO_PREVIEW = "video_preview/{clipId}"
    const val VIDEO_EDITOR = "video_editor/{clipId}"
    const val FACE_TRACKING = "face_tracking/{clipId}"
    const val QUALITY_ENHANCEMENT = "quality_enhancement/{clipId}"
    const val SUBTITLE_EDITOR = "subtitle_editor/{clipId}"
    const val EXPORT_SCREEN = "export_screen/{clipId}"
    const val SETTINGS = "settings"
    const val SUBSCRIPTION = "subscription"
    const val NOTIFICATIONS = "notifications"

    fun processingConfig(projectId: String) = "processing_config/$projectId"
    fun analysisProgress(projectId: String) = "analysis_progress/$projectId"
    fun momentsResults(projectId: String) = "moments_results/$projectId"
    fun clipResults(projectId: String) = "clip_results/$projectId"
    fun videoPreview(clipId: String) = "video_preview/$clipId"
    fun videoEditor(clipId: String) = "video_editor/$clipId"
    fun faceTracking(clipId: String) = "face_tracking/$clipId"
    fun qualityEnhancement(clipId: String) = "quality_enhancement/$clipId"
    fun subtitleEditor(clipId: String) = "subtitle_editor/$clipId"
    fun exportScreen(clipId: String) = "export_screen/$clipId"
}

enum class TopLevelTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(AppRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    PROJECTS(AppRoutes.PROJECTS, "Projects", Icons.Filled.Folder, Icons.Outlined.Folder),
    CLIPS(AppRoutes.CLIPS, "Clips", Icons.Filled.AutoAwesomeMotion, Icons.Outlined.AutoAwesomeMotion),
    EDITOR(AppRoutes.EDITOR_TAB, "Editor", Icons.Filled.Tune, Icons.Outlined.Tune),
    PROFILE(AppRoutes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}
