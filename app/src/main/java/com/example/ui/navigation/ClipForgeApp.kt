package com.example.ui.navigation

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.ThemePreference
import com.example.domain.UserPlan
import com.example.ui.screens.AdvancedVideoEditorScreen
import com.example.ui.screens.AnalysisProgressScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClipGenerationResultsScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.FaceTrackingSettingsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InterestingMomentsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProcessingConfigScreen
import com.example.ui.screens.ProcessingNotificationsScreen
import com.example.ui.screens.ProjectHistoryScreen
import com.example.ui.screens.QualityEnhancementSettingsScreen
import com.example.ui.screens.SettingsAndProfileScreen
import com.example.ui.screens.SourcePreviewScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.SubtitleEditorScreen
import com.example.ui.screens.VideoPreviewScreen
import com.example.ui.screens.YouTubeUrlInputScreen
import com.example.ui.theme.ClipForgeTheme
import com.example.ui.viewmodel.AsyncUiState
import com.example.ui.viewmodel.StudioViewModel

@Composable
fun ClipForgeApp(viewModel: StudioViewModel = viewModel()) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val projects by viewModel.projects.collectAsStateWithLifecycle()
    val allClips by viewModel.allClips.collectAsStateWithLifecycle()
    val jobs by viewModel.jobs.collectAsStateWithLifecycle()
    val unreadJobs by viewModel.unreadJobCount.collectAsStateWithLifecycle()
    val exports by viewModel.exports.collectAsStateWithLifecycle()

    val activeProject by viewModel.activeProject.collectAsStateWithLifecycle()
    val activeCandidates by viewModel.activeCandidates.collectAsStateWithLifecycle()
    val activeProjectClips by viewModel.activeProjectClips.collectAsStateWithLifecycle()
    val activeClip by viewModel.activeClip.collectAsStateWithLifecycle()
    val activeSubtitles by viewModel.activeClipSubtitles.collectAsStateWithLifecycle()

    val urlInput by viewModel.urlInput.collectAsStateWithLifecycle()
    val pendingLocalUri by viewModel.pendingLocalVideoUri.collectAsStateWithLifecycle()
    val validationState by viewModel.validationState.collectAsStateWithLifecycle()
    val analysisConfig by viewModel.analysisConfig.collectAsStateWithLifecycle()
    val sortOption by viewModel.clipSortOption.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val lastExportOutcome by viewModel.lastExportOutcome.collectAsStateWithLifecycle()

    val darkTheme = when (session.themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { }
    )
    LaunchedEffect(session.isLoggedIn, session.notificationsEnabled) {
        if (session.isLoggedIn && session.notificationsEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(bannerMessage) {
        bannerMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    val topLevelRoutes = remember { TopLevelTab.entries.map { it.route }.toSet() }
    val showPrimaryNav = currentRoute in topLevelRoutes

    ClipForgeTheme(darkTheme = darkTheme) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showPrimaryNav && !useRail) {
                        NavigationBar {
                            TopLevelTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(AppRoutes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showPrimaryNav && useRail) {
                        NavigationRail {
                            TopLevelTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(tab.route) {
                                            popUpTo(AppRoutes.HOME) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = AppRoutes.SPLASH,
                        modifier = Modifier.weight(1f)
                    ) {
                        // 1. Splash
                        composable(AppRoutes.SPLASH) {
                            SplashScreen(
                                onFinished = {
                                    val dest = when {
                                        session.isLoggedIn -> AppRoutes.HOME
                                        session.onboardingCompleted -> AppRoutes.AUTH
                                        else -> AppRoutes.ONBOARDING
                                    }
                                    navController.navigate(dest) {
                                        popUpTo(AppRoutes.SPLASH) { inclusive = true }
                                    }
                                }
                            )
                        }

                        // 2. Onboarding
                        composable(AppRoutes.ONBOARDING) {
                            OnboardingScreen(
                                onGetStarted = {
                                    viewModel.completeOnboarding()
                                    navController.navigate(AppRoutes.AUTH) {
                                        popUpTo(AppRoutes.ONBOARDING) { inclusive = true }
                                    }
                                },
                                onSkip = {
                                    viewModel.completeOnboarding()
                                    navController.navigate(AppRoutes.AUTH) {
                                        popUpTo(AppRoutes.ONBOARDING) { inclusive = true }
                                    }
                                }
                            )
                        }

                        // 3. Login & Registration
                        composable(AppRoutes.AUTH) {
                            AuthScreen(
                                isLoading = authLoading,
                                errorMessage = authError,
                                backendUrl = session.backendBaseUrl,
                                onLogin = { email, pass ->
                                    viewModel.login(email, pass) {
                                        navController.navigate(AppRoutes.HOME) {
                                            popUpTo(AppRoutes.AUTH) { inclusive = true }
                                        }
                                    }
                                },
                                onRegister = { name, email, pass ->
                                    viewModel.register(name, email, pass) {
                                        navController.navigate(AppRoutes.HOME) {
                                            popUpTo(AppRoutes.AUTH) { inclusive = true }
                                        }
                                    }
                                },
                                onContinueLocally = {
                                    viewModel.continueLocally {
                                        navController.navigate(AppRoutes.HOME) {
                                            popUpTo(AppRoutes.AUTH) { inclusive = true }
                                        }
                                    }
                                },
                                onClearError = viewModel::clearAuthError
                            )
                        }

                        // 4. Home Dashboard
                        composable(AppRoutes.HOME) {
                            HomeDashboardScreen(
                                session = session,
                                urlInput = urlInput,
                                projects = projects,
                                clips = allClips,
                                jobs = jobs,
                                unreadJobs = unreadJobs,
                                onUrlChanged = viewModel::updateUrlInput,
                                onAnalyzeClick = {
                                    viewModel.validateUrlAndPreview {
                                        navController.navigate(AppRoutes.SOURCE_PREVIEW)
                                    }
                                },
                                onOpenUrlInput = { navController.navigate(AppRoutes.URL_INPUT) },
                                onPickLocalVideo = { uri ->
                                    viewModel.startProjectFromLocalVideo(uri) { pid ->
                                        navController.navigate(AppRoutes.processingConfig(pid))
                                    }
                                },
                                onOpenProject = { project ->
                                    viewModel.setActiveProject(project.id)
                                    navController.navigate(AppRoutes.momentsResults(project.id))
                                },
                                onOpenClip = { clip ->
                                    viewModel.setActiveClip(clip.id)
                                    navController.navigate(AppRoutes.videoPreview(clip.id))
                                },
                                onOpenProjectsTab = { navController.navigate(AppRoutes.PROJECTS) },
                                onOpenClipsTab = { navController.navigate(AppRoutes.CLIPS) },
                                onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                                onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                                onOpenSubscription = { navController.navigate(AppRoutes.SUBSCRIPTION) }
                            )
                        }

                        // 5. YouTube URL Input
                        composable(AppRoutes.URL_INPUT) {
                            YouTubeUrlInputScreen(
                                urlInput = urlInput,
                                validationState = validationState,
                                onUrlChanged = viewModel::updateUrlInput,
                                onValidate = {
                                    viewModel.validateUrlAndPreview {
                                        navController.navigate(AppRoutes.SOURCE_PREVIEW)
                                    }
                                },
                                onPickLocalVideo = { uri ->
                                    viewModel.startProjectFromLocalVideo(uri) { pid ->
                                        navController.navigate(AppRoutes.processingConfig(pid))
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 6. Source Preview
                        composable(AppRoutes.SOURCE_PREVIEW) {
                            val validated = (validationState as? AsyncUiState.Success)?.data
                            SourcePreviewScreen(
                                validation = validated,
                                pendingLocalVideoUri = pendingLocalUri,
                                onAttachLocalVideo = viewModel::selectLocalVideoUri,
                                onContinueToConfig = {
                                    viewModel.createProjectAndGoToConfig { pid ->
                                        navController.navigate(AppRoutes.processingConfig(pid))
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 7. Processing Configuration
                        composable(
                            route = AppRoutes.PROCESSING_CONFIG,
                            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
                        ) { entry ->
                            val pid = entry.arguments?.getString("projectId") ?: ""
                            LaunchedEffect(pid) { viewModel.setActiveProject(pid) }
                            ProcessingConfigScreen(
                                project = activeProject,
                                config = analysisConfig,
                                isPro = session.plan == UserPlan.PRO,
                                onUpdateConfig = viewModel::updateAnalysisConfig,
                                onStartAnalysis = {
                                    navController.navigate(AppRoutes.analysisProgress(pid))
                                    viewModel.runAnalysis(pid) {
                                        navController.navigate(AppRoutes.momentsResults(pid)) {
                                            popUpTo(AppRoutes.analysisProgress(pid)) { inclusive = true }
                                        }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 8. AI Analysis Progress
                        composable(
                            route = AppRoutes.ANALYSIS_PROGRESS,
                            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
                        ) { entry ->
                            val pid = entry.arguments?.getString("projectId") ?: ""
                            LaunchedEffect(pid) { viewModel.setActiveProject(pid) }
                            AnalysisProgressScreen(
                                project = activeProject,
                                onRetry = {
                                    viewModel.runAnalysis(pid) {
                                        navController.navigate(AppRoutes.momentsResults(pid)) {
                                            popUpTo(AppRoutes.analysisProgress(pid)) { inclusive = true }
                                        }
                                    }
                                },
                                onCancel = { navController.popBackStack() }
                            )
                        }

                        // 9. Interesting Moments Results
                        composable(
                            route = AppRoutes.MOMENTS_RESULTS,
                            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
                        ) { entry ->
                            val pid = entry.arguments?.getString("projectId") ?: ""
                            LaunchedEffect(pid) { viewModel.setActiveProject(pid) }
                            val sorted = remember(activeCandidates, sortOption) {
                                viewModel.sortedCandidates(activeCandidates, sortOption)
                            }
                            InterestingMomentsScreen(
                                project = activeProject,
                                candidates = sorted,
                                sortOption = sortOption,
                                onSelectSort = viewModel::setSortOption,
                                onToggleCandidate = viewModel::toggleCandidate,
                                onGenerateSelected = {
                                    viewModel.generateClips(pid) {
                                        navController.navigate(AppRoutes.clipResults(pid))
                                    }
                                },
                                onGenerateSingle = { cid ->
                                    viewModel.generateClips(pid, singleCandidateId = cid) {
                                        navController.navigate(AppRoutes.clipResults(pid))
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 10. Clip Generation Results (Project)
                        composable(
                            route = AppRoutes.CLIP_RESULTS,
                            arguments = listOf(navArgument("projectId") { type = NavType.StringType })
                        ) { entry ->
                            val pid = entry.arguments?.getString("projectId") ?: ""
                            LaunchedEffect(pid) { viewModel.setActiveProject(pid) }
                            ClipGenerationResultsScreen(
                                title = "Generated Clips",
                                clips = activeProjectClips,
                                onPreviewClip = { clip ->
                                    viewModel.setActiveClip(clip.id)
                                    navController.navigate(AppRoutes.videoPreview(clip.id))
                                },
                                onEditClip = { clip ->
                                    viewModel.setActiveClip(clip.id)
                                    navController.navigate(AppRoutes.videoEditor(clip.id))
                                },
                                onExportClip = { clip ->
                                    viewModel.setActiveClip(clip.id)
                                    navController.navigate(AppRoutes.exportScreen(clip.id))
                                },
                                onRegenerateAll = {
                                    viewModel.generateClips(pid) { }
                                },
                                onBatchZip = {
                                    viewModel.exportBatchZip(activeProjectClips)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Primary Tab: Clips Library
                        composable(AppRoutes.CLIPS) {
                            ClipGenerationResultsScreen(
                                title = "All Generated Clips (${allClips.size})",
                                clips = allClips,
                                onPreviewClip = { clip ->
                                    viewModel.setActiveClip(clip.id)
                                    navController.navigate(AppRoutes.videoPreview(clip.id))
                                },
                                onEditClip = { clip ->
                                    viewModel.setActiveClip(clip.id)
                                    navController.navigate(AppRoutes.videoEditor(clip.id))
                                },
                                onExportClip = { clip ->
                                    viewModel.setActiveClip(clip.id)
                                    navController.navigate(AppRoutes.exportScreen(clip.id))
                                },
                                onBatchZip = if (allClips.isNotEmpty()) {
                                    { viewModel.exportBatchZip(allClips) }
                                } else null
                            )
                        }

                        // 11. Video Preview
                        composable(
                            route = AppRoutes.VIDEO_PREVIEW,
                            arguments = listOf(navArgument("clipId") { type = NavType.StringType })
                        ) { entry ->
                            val cid = entry.arguments?.getString("clipId") ?: ""
                            LaunchedEffect(cid) { viewModel.setActiveClip(cid) }
                            VideoPreviewScreen(
                                clip = activeClip,
                                cues = activeSubtitles,
                                onOpenEditor = { navController.navigate(AppRoutes.videoEditor(it)) },
                                onOpenExport = { navController.navigate(AppRoutes.exportScreen(it)) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // Primary Tab: Editor
                        composable(AppRoutes.EDITOR_TAB) {
                            LaunchedEffect(allClips) {
                                if (activeClip == null && allClips.isNotEmpty()) {
                                    viewModel.setActiveClip(allClips.first().id)
                                }
                            }
                            AdvancedVideoEditorScreen(
                                clip = activeClip,
                                cues = activeSubtitles,
                                canUndo = viewModel.canUndo(),
                                canRedo = viewModel.canRedo(),
                                onUpdateClip = viewModel::updateClipWithUndo,
                                onUndo = viewModel::undoClipEdit,
                                onRedo = viewModel::redoClipEdit,
                                onOpenFaceTracking = { navController.navigate(AppRoutes.faceTracking(it)) },
                                onOpenEnhancement = { navController.navigate(AppRoutes.qualityEnhancement(it)) },
                                onOpenSubtitles = { navController.navigate(AppRoutes.subtitleEditor(it)) },
                                onOpenExport = { navController.navigate(AppRoutes.exportScreen(it)) }
                            )
                        }

                        // 12. Advanced Video Editor
                        composable(
                            route = AppRoutes.VIDEO_EDITOR,
                            arguments = listOf(navArgument("clipId") { type = NavType.StringType })
                        ) { entry ->
                            val cid = entry.arguments?.getString("clipId") ?: ""
                            LaunchedEffect(cid) { viewModel.setActiveClip(cid) }
                            AdvancedVideoEditorScreen(
                                clip = activeClip,
                                cues = activeSubtitles,
                                canUndo = viewModel.canUndo(),
                                canRedo = viewModel.canRedo(),
                                onUpdateClip = viewModel::updateClipWithUndo,
                                onUndo = viewModel::undoClipEdit,
                                onRedo = viewModel::redoClipEdit,
                                onOpenFaceTracking = { navController.navigate(AppRoutes.faceTracking(it)) },
                                onOpenEnhancement = { navController.navigate(AppRoutes.qualityEnhancement(it)) },
                                onOpenSubtitles = { navController.navigate(AppRoutes.subtitleEditor(it)) },
                                onOpenExport = { navController.navigate(AppRoutes.exportScreen(it)) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 13. Face Tracking Settings
                        composable(
                            route = AppRoutes.FACE_TRACKING,
                            arguments = listOf(navArgument("clipId") { type = NavType.StringType })
                        ) { entry ->
                            val cid = entry.arguments?.getString("clipId") ?: ""
                            LaunchedEffect(cid) { viewModel.setActiveClip(cid) }
                            FaceTrackingSettingsScreen(
                                clip = activeClip,
                                cues = activeSubtitles,
                                isPro = session.plan == UserPlan.PRO,
                                onUpdateClip = viewModel::updateClipWithUndo,
                                onRunMlKitScan = viewModel::runMlKitFaceScan,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 14. Quality Enhancement Settings
                        composable(
                            route = AppRoutes.QUALITY_ENHANCEMENT,
                            arguments = listOf(navArgument("clipId") { type = NavType.StringType })
                        ) { entry ->
                            val cid = entry.arguments?.getString("clipId") ?: ""
                            LaunchedEffect(cid) { viewModel.setActiveClip(cid) }
                            QualityEnhancementSettingsScreen(
                                clip = activeClip,
                                cues = activeSubtitles,
                                isPro = session.plan == UserPlan.PRO,
                                onUpdateClip = viewModel::updateClipWithUndo,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 15. Subtitle Editor
                        composable(
                            route = AppRoutes.SUBTITLE_EDITOR,
                            arguments = listOf(navArgument("clipId") { type = NavType.StringType })
                        ) { entry ->
                            val cid = entry.arguments?.getString("clipId") ?: ""
                            LaunchedEffect(cid) { viewModel.setActiveClip(cid) }
                            SubtitleEditorScreen(
                                clip = activeClip,
                                cues = activeSubtitles,
                                onUpdateClip = viewModel::updateClipWithUndo,
                                onUpdateCue = viewModel::updateSubtitleCue,
                                onTranslate = viewModel::translateSubtitles,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 16. Export Screen
                        composable(
                            route = AppRoutes.EXPORT_SCREEN,
                            arguments = listOf(navArgument("clipId") { type = NavType.StringType })
                        ) { entry ->
                            val cid = entry.arguments?.getString("clipId") ?: ""
                            LaunchedEffect(cid) { viewModel.setActiveClip(cid) }
                            ExportScreen(
                                clip = activeClip,
                                projectClips = activeProjectClips.ifEmpty { allClips },
                                lastOutcome = lastExportOutcome,
                                exports = exports,
                                onUpdateClip = viewModel::updateClipWithUndo,
                                onExportClip = viewModel::exportClip,
                                onExportZip = viewModel::exportBatchZip,
                                onBuildShareIntent = { outcome ->
                                    val mime = when (outcome.format) {
                                        "ZIP" -> "application/zip"
                                        "SRT", "VTT" -> "text/plain"
                                        else -> "video/mp4"
                                    }
                                    viewModel.repository.exportEngine.buildShareIntent(
                                        outcome.uri,
                                        mime,
                                        outcome.fileName
                                    )
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 17. Project History (Primary Projects Tab)
                        composable(AppRoutes.PROJECTS) {
                            ProjectHistoryScreen(
                                projects = projects,
                                onOpenProject = { project ->
                                    viewModel.setActiveProject(project.id)
                                    navController.navigate(AppRoutes.momentsResults(project.id))
                                },
                                onRenameProject = viewModel::renameProject,
                                onDeleteProject = viewModel::deleteProject,
                                onRetryProject = { pid ->
                                    navController.navigate(AppRoutes.analysisProgress(pid))
                                    viewModel.runAnalysis(pid) {
                                        navController.navigate(AppRoutes.momentsResults(pid)) {
                                            popUpTo(AppRoutes.analysisProgress(pid)) { inclusive = true }
                                        }
                                    }
                                },
                                onCreateNew = { navController.navigate(AppRoutes.URL_INPUT) }
                            )
                        }

                        // Primary Tab: Profile & Settings
                        composable(AppRoutes.PROFILE) {
                            SettingsAndProfileScreen(
                                session = session,
                                isStandaloneSettings = false,
                                onSetTheme = viewModel::setTheme,
                                onSetDefaultAspect = viewModel::setDefaultAspect,
                                onSetDefaultQuality = viewModel::setDefaultQuality,
                                onSetNotifications = viewModel::setNotificationsEnabled,
                                onTestBackend = viewModel::testBackendConnection,
                                onOpenSubscription = { navController.navigate(AppRoutes.SUBSCRIPTION) },
                                onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                                onSignOut = {
                                    viewModel.signOut()
                                    navController.navigate(AppRoutes.AUTH) {
                                        popUpTo(AppRoutes.HOME) { inclusive = true }
                                    }
                                }
                            )
                        }

                        // 18. Standalone Settings
                        composable(AppRoutes.SETTINGS) {
                            SettingsAndProfileScreen(
                                session = session,
                                isStandaloneSettings = true,
                                onSetTheme = viewModel::setTheme,
                                onSetDefaultAspect = viewModel::setDefaultAspect,
                                onSetDefaultQuality = viewModel::setDefaultQuality,
                                onSetNotifications = viewModel::setNotificationsEnabled,
                                onTestBackend = viewModel::testBackendConnection,
                                onOpenSubscription = { navController.navigate(AppRoutes.SUBSCRIPTION) },
                                onOpenNotifications = { navController.navigate(AppRoutes.NOTIFICATIONS) },
                                onSignOut = {
                                    viewModel.signOut()
                                    navController.navigate(AppRoutes.AUTH) {
                                        popUpTo(AppRoutes.HOME) { inclusive = true }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 19. Subscription Screen
                        composable(AppRoutes.SUBSCRIPTION) {
                            SubscriptionScreen(
                                session = session,
                                onSelectPlan = viewModel::setUserPlan,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 20. Processing Notifications
                        composable(AppRoutes.NOTIFICATIONS) {
                            ProcessingNotificationsScreen(
                                jobs = jobs,
                                onMarkAllRead = viewModel::markNotificationsRead,
                                onClearCompleted = viewModel::clearCompletedNotifications,
                                onOpenProject = { pid ->
                                    viewModel.setActiveProject(pid)
                                    navController.navigate(AppRoutes.momentsResults(pid))
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
