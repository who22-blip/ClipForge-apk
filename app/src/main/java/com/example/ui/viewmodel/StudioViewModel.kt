package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ClipCandidateEntity
import com.example.data.local.ExportRecordEntity
import com.example.data.local.GeneratedClipEntity
import com.example.data.local.ProcessingJobEntity
import com.example.data.local.ProjectEntity
import com.example.data.local.SubtitleCueEntity
import com.example.data.local.TranscriptSegmentEntity
import com.example.data.local.UserSessionState
import com.example.data.repository.ClipForgeRepository
import com.example.domain.AnalysisConfig
import com.example.domain.AspectRatioOption
import com.example.domain.ClipSortOption
import com.example.domain.ExportOutcome
import com.example.domain.MomentCategory
import com.example.domain.QualityPreset
import com.example.domain.ThemePreference
import com.example.domain.UserPlan
import com.example.domain.YouTubeValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AsyncUiState<out T> {
    data object Idle : AsyncUiState<Nothing>
    data object Loading : AsyncUiState<Nothing>
    data class Success<T>(val data: T) : AsyncUiState<T>
    data class Error(val message: String) : AsyncUiState<Nothing>
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    val repository = ClipForgeRepository(application)

    val session: StateFlow<UserSessionState> = repository.sessionFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserSessionState())

    val projects: StateFlow<List<ProjectEntity>> = repository.projectsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allClips: StateFlow<List<GeneratedClipEntity>> = repository.allClipsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val jobs: StateFlow<List<ProcessingJobEntity>> = repository.jobsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val unreadJobCount: StateFlow<Int> = jobs.map { list -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val exports: StateFlow<List<ExportRecordEntity>> = repository.exportsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _activeProjectId = MutableStateFlow<String?>(null)
    val activeProjectId: StateFlow<String?> = _activeProjectId.asStateFlow()

    private val _activeClipId = MutableStateFlow<String?>(null)
    val activeClipId: StateFlow<String?> = _activeClipId.asStateFlow()

    val activeProject: StateFlow<ProjectEntity?> = _activeProjectId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.observeProject(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeTranscript: StateFlow<List<TranscriptSegmentEntity>> = _activeProjectId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeTranscript(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeCandidates: StateFlow<List<ClipCandidateEntity>> = _activeProjectId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeCandidates(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeProjectClips: StateFlow<List<GeneratedClipEntity>> = _activeProjectId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeClipsForProject(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeClip: StateFlow<GeneratedClipEntity?> = _activeClipId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.observeClip(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeClipSubtitles: StateFlow<List<SubtitleCueEntity>> = _activeClipId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.observeSubtitles(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _urlInput = MutableStateFlow("")
    val urlInput: StateFlow<String> = _urlInput.asStateFlow()

    private val _pendingLocalVideoUri = MutableStateFlow<Uri?>(null)
    val pendingLocalVideoUri: StateFlow<Uri?> = _pendingLocalVideoUri.asStateFlow()

    private val _validationState = MutableStateFlow<AsyncUiState<YouTubeValidationResult>>(AsyncUiState.Idle)
    val validationState: StateFlow<AsyncUiState<YouTubeValidationResult>> = _validationState.asStateFlow()

    private val _analysisConfig = MutableStateFlow(AnalysisConfig())
    val analysisConfig: StateFlow<AnalysisConfig> = _analysisConfig.asStateFlow()

    private val _analysisStatusMessage = MutableStateFlow<String?>(null)
    val analysisStatusMessage: StateFlow<String?> = _analysisStatusMessage.asStateFlow()

    private val _clipSortOption = MutableStateFlow(ClipSortOption.MOST_INTERESTING)
    val clipSortOption: StateFlow<ClipSortOption> = _clipSortOption.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _lastExportOutcome = MutableStateFlow<ExportOutcome?>(null)
    val lastExportOutcome: StateFlow<ExportOutcome?> = _lastExportOutcome.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Undo / Redo for clip edits
    private val undoStack = ArrayDeque<GeneratedClipEntity>()
    private val redoStack = ArrayDeque<GeneratedClipEntity>()

    fun clearBanner() { _bannerMessage.value = null }
    fun clearAuthError() { _authError.value = null }

    fun updateUrlInput(url: String) {
        _urlInput.value = url
    }

    fun selectLocalVideoUri(uri: Uri?) {
        _pendingLocalVideoUri.value = uri
    }

    fun setActiveProject(projectId: String) {
        _activeProjectId.value = projectId
    }

    fun setActiveClip(clipId: String) {
        undoStack.clear()
        redoStack.clear()
        _activeClipId.value = clipId
    }

    fun updateAnalysisConfig(transform: (AnalysisConfig) -> AnalysisConfig) {
        _analysisConfig.value = transform(_analysisConfig.value)
    }

    fun setSortOption(option: ClipSortOption) {
        _clipSortOption.value = option
    }

    fun sortedCandidates(raw: List<ClipCandidateEntity>, sort: ClipSortOption): List<ClipCandidateEntity> {
        return when (sort) {
            ClipSortOption.MOST_INTERESTING -> raw.sortedByDescending { it.scoreOverall }
            ClipSortOption.HIGHEST_HOOK -> raw.sortedByDescending { it.hookStrength }
            ClipSortOption.FUNNY -> raw.sortedByDescending {
                (if (it.category == MomentCategory.FUNNY.name) 100 else 0) + it.emotionalEngagement
            }
            ClipSortOption.EMOTIONAL -> raw.sortedByDescending { it.emotionalEngagement }
            ClipSortOption.EDUCATIONAL -> raw.sortedByDescending {
                (if (it.category == MomentCategory.EDUCATIONAL.name) 100 else 0) + it.informationDensity
            }
            ClipSortOption.SHORTEST -> raw.sortedBy { it.durationSec }
            ClipSortOption.LONGEST -> raw.sortedByDescending { it.durationSec }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { repository.prefs.completeOnboarding() }
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            repository.loginUser(email, password)
                .onSuccess {
                    _authLoading.value = false
                    onSuccess()
                }
                .onFailure {
                    _authLoading.value = false
                    _authError.value = it.localizedMessage ?: "Sign in failed"
                }
        }
    }

    fun register(name: String, email: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            repository.registerUser(name, email, password)
                .onSuccess {
                    _authLoading.value = false
                    onSuccess()
                }
                .onFailure {
                    _authLoading.value = false
                    _authError.value = it.localizedMessage ?: "Registration failed"
                }
        }
    }

    fun continueLocally(onSuccess: () -> Unit) {
        viewModelScope.launch {
            repository.continueWithLocalWorkspace()
            onSuccess()
        }
    }

    fun signOut() {
        viewModelScope.launch { repository.prefs.signOut() }
    }

    fun validateUrlAndPreview(onValidated: () -> Unit) {
        val currentUrl = _urlInput.value.trim()
        viewModelScope.launch {
            _validationState.value = AsyncUiState.Loading
            val res = repository.validateYouTubeSource(currentUrl)
            if (res.isValid) {
                _validationState.value = AsyncUiState.Success(res)
                onValidated()
            } else {
                _validationState.value = AsyncUiState.Error(res.errorMessage ?: "Invalid YouTube URL")
            }
        }
    }

    fun startProjectFromLocalVideo(uri: Uri, onReady: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            _pendingLocalVideoUri.value = uri
            val placeholderValidation = YouTubeValidationResult(
                isValid = true,
                normalizedUrl = uri.toString(),
                videoId = null,
                isLiveUrl = false,
                title = null,
                channelName = "Device Video Import",
                thumbnailUrl = null,
                width = null,
                height = null,
                durationEstimateSec = null,
                accessibilityStatus = "AUTHORIZED_LOCAL_BYTES",
                canDirectDownloadBytes = true,
                legalNotice = "Authorized local video selected via Android Photo Picker. Full ML Kit face tracking & MP4 export enabled."
            )
            val project = repository.createProjectFromValidation(placeholderValidation, uri, _analysisConfig.value)
            _activeProjectId.value = project.id
            _validationState.value = AsyncUiState.Success(placeholderValidation)
            _isBusy.value = false
            onReady(project.id)
        }
    }

    fun createProjectAndGoToConfig(onProjectCreated: (String) -> Unit) {
        val validated = (_validationState.value as? AsyncUiState.Success)?.data ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val project = repository.createProjectFromValidation(
                validation = validated,
                localVideoUri = _pendingLocalVideoUri.value,
                config = _analysisConfig.value
            )
            _activeProjectId.value = project.id
            _isBusy.value = false
            onProjectCreated(project.id)
        }
    }

    fun attachVideoToActiveProject(uri: Uri) {
        val projectId = _activeProjectId.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.attachLocalVideoToProject(projectId, uri)
            _pendingLocalVideoUri.value = uri
            _bannerMessage.value = "Authorized local video attached — ML Kit face tracking & MP4 trimming unlocked."
            _isBusy.value = false
        }
    }

    fun runAnalysis(projectId: String, onFinished: () -> Unit) {
        viewModelScope.launch {
            _activeProjectId.value = projectId
            _isBusy.value = true
            repository.runAiAnalysis(projectId, _analysisConfig.value)
                .onSuccess { msg ->
                    _analysisStatusMessage.value = msg
                    _isBusy.value = false
                    onFinished()
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Analysis failed"
                    _isBusy.value = false
                }
        }
    }

    fun toggleCandidate(candidateId: String, selected: Boolean) {
        viewModelScope.launch { repository.toggleCandidateSelection(candidateId, selected) }
    }

    fun generateClips(projectId: String, singleCandidateId: String? = null, onGenerated: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val ids = singleCandidateId?.let { listOf(it) }
            repository.generateClipsFromCandidates(projectId, ids)
                .onSuccess { list ->
                    list.firstOrNull()?.let { _activeClipId.value = it.id }
                    _bannerMessage.value = "Generated ${list.size} short clip(s)!"
                    _isBusy.value = false
                    onGenerated()
                }
                .onFailure {
                    _bannerMessage.value = it.localizedMessage ?: "Could not generate clips"
                    _isBusy.value = false
                }
        }
    }

    fun updateClipWithUndo(transform: (GeneratedClipEntity) -> GeneratedClipEntity) {
        val current = activeClip.value ?: return
        undoStack.addLast(current)
        if (undoStack.size > 25) undoStack.removeFirst()
        redoStack.clear()
        val updated = transform(current)
        viewModelScope.launch { repository.saveClip(updated) }
    }

    fun undoClipEdit() {
        val current = activeClip.value ?: return
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(current)
        viewModelScope.launch { repository.saveClip(prev) }
    }

    fun redoClipEdit() {
        val current = activeClip.value ?: return
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(current)
        viewModelScope.launch { repository.saveClip(next) }
    }

    fun canUndo(): Boolean = undoStack.isNotEmpty()
    fun canRedo(): Boolean = redoStack.isNotEmpty()

    fun runMlKitFaceScan(clipId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.scanFacesForClip(clipId)
                .onSuccess { res -> _bannerMessage.value = res.summary }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Face scan failed" }
            _isBusy.value = false
        }
    }

    fun updateSubtitleCue(cue: SubtitleCueEntity) {
        viewModelScope.launch { repository.updateSubtitleCue(cue) }
    }

    fun translateSubtitles(clipId: String, language: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.translateClipSubtitles(clipId, language)
                .onSuccess { isSample ->
                    _bannerMessage.value = if (isSample) {
                        "Translated to $language (Sample mode — connect Firebase AI Logic or backend for neural translation)."
                    } else {
                        "Subtitles translated to $language."
                    }
                }
            _isBusy.value = false
        }
    }

    fun exportClip(clipId: String, format: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.exportClipArtifact(clipId, format)
                .onSuccess { outcome ->
                    _lastExportOutcome.value = outcome
                    _bannerMessage.value = outcome.note
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Export failed"
                }
            _isBusy.value = false
        }
    }

    fun exportBatchZip(clips: List<GeneratedClipEntity>) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.exportAllAsZip(clips)
                .onSuccess { outcome ->
                    _lastExportOutcome.value = outcome
                    _bannerMessage.value = outcome.note
                }
                .onFailure { err ->
                    _bannerMessage.value = err.localizedMessage ?: "Batch ZIP export failed"
                }
            _isBusy.value = false
        }
    }

    fun renameProject(projectId: String, title: String) {
        viewModelScope.launch { repository.renameProject(projectId, title) }
    }

    fun deleteProject(projectId: String) {
        viewModelScope.launch {
            repository.deleteProject(projectId)
            if (_activeProjectId.value == projectId) _activeProjectId.value = null
            _bannerMessage.value = "Project deleted"
        }
    }

    fun setTheme(pref: ThemePreference) {
        viewModelScope.launch { repository.prefs.setTheme(pref) }
    }

    fun setDefaultAspect(aspect: AspectRatioOption) {
        viewModelScope.launch { repository.prefs.setDefaultAspect(aspect) }
    }

    fun setDefaultQuality(quality: QualityPreset) {
        viewModelScope.launch { repository.prefs.setDefaultQuality(quality) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.prefs.setNotificationsEnabled(enabled) }
    }

    fun testBackendConnection(url: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.checkBackendHealth(url)
                .onSuccess { info -> _bannerMessage.value = "Connected: $info" }
                .onFailure { err -> _bannerMessage.value = "Server unreachable: ${err.localizedMessage ?: "timeout"}" }
            _isBusy.value = false
        }
    }

    fun setUserPlan(plan: UserPlan) {
        viewModelScope.launch {
            repository.prefs.setPlan(plan)
            _bannerMessage.value = "Switched to ${plan.label} plan."
        }
    }

    fun markNotificationsRead() {
        viewModelScope.launch { repository.markAllNotificationsRead() }
    }

    fun clearCompletedNotifications() {
        viewModelScope.launch { repository.clearCompletedNotifications() }
    }
}
