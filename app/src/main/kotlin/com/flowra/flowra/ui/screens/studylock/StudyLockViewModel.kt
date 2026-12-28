package com.flowra.flowra.ui.screens.studylock

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowra.flowra.StudyLockManager
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.data.repository.StudyLockRepository
import com.flowra.flowra.domain.model.BlockedApp
import com.flowra.flowra.domain.model.InstalledAppInfo
import com.flowra.flowra.domain.model.PermissionStatus
import com.flowra.flowra.domain.model.StudyLockAttempt
import com.flowra.flowra.domain.model.StudyLockLiveState
import com.flowra.flowra.domain.model.StudyLockSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StudyLockCelebration(
    val title: String,
    val subtitle: String,
    val durationMinutes: Int,
    val blockedAttempts: Int,
)

private data class StudyLockAuxState(
    val searchQuery: String = "",
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = false,
    val expandedSessionId: Int? = null,
    val sessionAttempts: Map<Int, List<StudyLockAttempt>> = emptyMap(),
    val liveRemainingSecondsOverride: Long? = null,
    val celebration: StudyLockCelebration? = null,
)

data class StudyLockUiState(
    val masterEnabled: Boolean = true,
    val permissions: PermissionStatus = PermissionStatus(),
    val liveState: StudyLockLiveState = StudyLockLiveState(),
    val blockedApps: List<BlockedApp> = emptyList(),
    val sessionHistory: List<StudyLockSession> = emptyList(),
    val searchQuery: String = "",
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingApps: Boolean = false,
    val expandedSessionId: Int? = null,
    val sessionAttempts: Map<Int, List<StudyLockAttempt>> = emptyMap(),
    val celebration: StudyLockCelebration? = null,
) {
    val activeBlockedApps: List<BlockedApp> get() = blockedApps.filter { it.isBlocked }

    val filteredBlockedApps: List<BlockedApp>
        get() {
            val q = searchQuery.trim()
            if (q.isEmpty()) return blockedApps
            return blockedApps.filter {
                it.appName.contains(q, ignoreCase = true) ||
                    it.packageName.contains(q, ignoreCase = true)
            }
        }
}

@HiltViewModel
class StudyLockViewModel @Inject constructor(
    private val studyLockRepository: StudyLockRepository,
    private val settingsManager: SettingsManager,
) : ViewModel() {

    private val auxState = MutableStateFlow(StudyLockAuxState())
    private var tickerJob: Job? = null
    private var wasLockActive: Boolean = false
    private var lastActiveTitle: String = "Study Session"
    private var lastActiveDurationMinutes: Int = 25
    private var lastActiveAttempts: Int = 0

    val uiState: StateFlow<StudyLockUiState> = combine(
        settingsManager.settingsFlow,
        studyLockRepository.permissions,
        studyLockRepository.liveState,
        studyLockRepository.blockedApps,
        studyLockRepository.sessionHistory,
        auxState,
    ) { values ->
        val settings = values[0] as com.flowra.flowra.domain.model.AppSettings
        val permissions = values[1] as PermissionStatus
        val live = values[2] as StudyLockLiveState
        @Suppress("UNCHECKED_CAST")
        val blocked = values[3] as List<BlockedApp>
        @Suppress("UNCHECKED_CAST")
        val history = values[4] as List<StudyLockSession>
        val aux = values[5] as StudyLockAuxState

        val effectiveLive = if (live.isActive && aux.liveRemainingSecondsOverride != null) {
            live.copy(remainingSeconds = aux.liveRemainingSecondsOverride)
        } else {
            live
        }

        StudyLockUiState(
            masterEnabled = settings.studyLockMasterEnabled,
            permissions = permissions,
            liveState = effectiveLive,
            blockedApps = blocked,
            sessionHistory = history,
            searchQuery = aux.searchQuery,
            installedApps = aux.installedApps,
            isLoadingApps = aux.isLoadingApps,
            expandedSessionId = aux.expandedSessionId,
            sessionAttempts = aux.sessionAttempts,
            celebration = aux.celebration,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudyLockUiState(),
    )

    init {
        refreshAll()
        observeLiveSessionTicker()
    }

    private fun observeLiveSessionTicker() {
        viewModelScope.launch {
            studyLockRepository.liveState.collect { live ->
                if (live.isActive) {
                    wasLockActive = true
                    lastActiveTitle = live.taskTitle
                    lastActiveDurationMinutes = live.durationMinutes
                    lastActiveAttempts = live.blockedAttempts
                    startTickerIfNeeded()
                } else {
                    stopTicker()
                    if (wasLockActive) {
                        wasLockActive = false
                        // The foreground service usually ends the session before this screen's ticker does.
                        if (System.currentTimeMillis() >= StudyLockManager.endTimeMillis - 1_000) {
                            showCelebration(lastActiveTitle, lastActiveDurationMinutes, lastActiveAttempts)
                        }
                        studyLockRepository.loadSessionHistory()
                    }
                }
            }
        }
    }

    private fun startTickerIfNeeded() {
        if (tickerJob?.isActive == true) return
        tickerJob = viewModelScope.launch {
            while (isActive && StudyLockManager.isLockActive) {
                val remaining = StudyLockManager.getRemainingSeconds()
                lastActiveAttempts = StudyLockManager.blockedAttemptsCount
                auxState.update { it.copy(liveRemainingSecondsOverride = remaining) }
                if (remaining <= 0L) {
                    val finishedTitle = StudyLockManager.currentTaskTitle
                    val finishedDuration = StudyLockManager.durationMinutes
                    val finishedAttempts = StudyLockManager.blockedAttemptsCount
                    wasLockActive = false
                    studyLockRepository.stopStudyLock(endedEarly = false, completed = true)
                    showCelebration(finishedTitle, finishedDuration, finishedAttempts)
                    break
                }
                delay(1_000L)
            }
        }
    }

    private fun showCelebration(taskTitle: String, durationMinutes: Int, attempts: Int) {
        auxState.update {
            it.copy(
                liveRemainingSecondsOverride = null,
                celebration = StudyLockCelebration(
                    title = "Study Lock Completed! 🎉",
                    subtitle = "Great job! You stayed focused on \"$taskTitle\".",
                    durationMinutes = durationMinutes,
                    blockedAttempts = attempts,
                ),
            )
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
        auxState.update { it.copy(liveRemainingSecondsOverride = null) }
    }

    fun refreshAll() {
        viewModelScope.launch {
            studyLockRepository.checkPermissions()
            studyLockRepository.loadBlockedApps()
            studyLockRepository.loadSessionHistory()
            val snapshot = StudyLockManager.getLiveStateSnapshot()
            if (snapshot.isActive) {
                startTickerIfNeeded()
            }
        }
    }

    fun onResume() {
        viewModelScope.launch {
            studyLockRepository.checkPermissions()
            studyLockRepository.loadSessionHistory()
            if (StudyLockManager.isLockActive) {
                auxState.update { it.copy(liveRemainingSecondsOverride = StudyLockManager.getRemainingSeconds()) }
                startTickerIfNeeded()
            }
        }
    }

    fun setMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsManager.studyLockMasterEnabled = enabled
            if (!enabled && StudyLockManager.isLockActive) {
                wasLockActive = false
                studyLockRepository.stopStudyLock(endedEarly = true, completed = false)
            }
        }
    }

    fun startStudyLock(taskTitle: String, durationMinutes: Int) {
        val cleanTitle = taskTitle.trim().ifEmpty { "Study Session" }
        viewModelScope.launch {
            if (!settingsManager.studyLockMasterEnabled) return@launch
            studyLockRepository.startStudyLock(
                taskId = null,
                taskTitle = cleanTitle,
                durationMinutes = durationMinutes,
            )
            auxState.update {
                it.copy(liveRemainingSecondsOverride = durationMinutes * 60L)
            }
            startTickerIfNeeded()
        }
    }

    fun endSessionEarly() {
        viewModelScope.launch {
            wasLockActive = false
            stopTicker()
            studyLockRepository.stopStudyLock(endedEarly = true, completed = false)
        }
    }

    fun dismissCelebration() {
        auxState.update { it.copy(celebration = null) }
    }

    fun updateSearchQuery(query: String) {
        auxState.update { it.copy(searchQuery = query) }
    }

    fun toggleAppBlocked(id: Int, isBlocked: Boolean) {
        viewModelScope.launch {
            studyLockRepository.toggleAppBlocked(id, isBlocked)
        }
    }

    fun addBlockedApp(packageName: String, appName: String) {
        viewModelScope.launch {
            studyLockRepository.addBlockedApp(packageName, appName)
        }
    }

    fun removeBlockedApp(id: Int) {
        viewModelScope.launch {
            studyLockRepository.removeBlockedApp(id)
        }
    }

    fun resetDefaultBlockedApps() {
        viewModelScope.launch {
            studyLockRepository.resetDefaultBlockedApps()
        }
    }

    fun loadInstalledApps() {
        if (auxState.value.installedApps.isNotEmpty() || auxState.value.isLoadingApps) return
        viewModelScope.launch {
            auxState.update { it.copy(isLoadingApps = true) }
            val apps = runCatching { studyLockRepository.getInstalledLaunchableApps() }
                .getOrElse { emptyList() }
            auxState.update { it.copy(installedApps = apps, isLoadingApps = false) }
        }
    }

    fun toggleSessionExpanded(sessionId: Int) {
        val currentlyExpanded = auxState.value.expandedSessionId
        if (currentlyExpanded == sessionId) {
            auxState.update { it.copy(expandedSessionId = null) }
            return
        }
        auxState.update { it.copy(expandedSessionId = sessionId) }
        if (!auxState.value.sessionAttempts.containsKey(sessionId)) {
            viewModelScope.launch {
                val attempts = runCatching { studyLockRepository.getAttemptsForSession(sessionId) }
                    .getOrElse { emptyList() }
                auxState.update { state ->
                    state.copy(sessionAttempts = state.sessionAttempts + (sessionId to attempts))
                }
            }
        }
    }

    fun openNotificationSettings() = studyLockRepository.openNotificationSettings()
    fun openExactAlarmSettings() = studyLockRepository.openExactAlarmSettings()
    fun openUsageAccessSettings() = studyLockRepository.openUsageAccessSettings()
    fun openOverlayPermissionSettings() = studyLockRepository.openOverlayPermissionSettings()
    fun openBatteryOptimizationSettings() = studyLockRepository.openBatteryOptimizationSettings()
    fun openAppInfoSettings() = studyLockRepository.openAppInfoSettings()

    override fun onCleared() {
        tickerJob?.cancel()
        super.onCleared()
    }
}
