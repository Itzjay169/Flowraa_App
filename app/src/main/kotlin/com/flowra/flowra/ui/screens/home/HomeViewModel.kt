package com.flowra.flowra.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowra.flowra.core.update.AppUpdateInfo
import com.flowra.flowra.core.update.AppUpdateManager
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.data.repository.ExpenseDashboardSnapshot
import com.flowra.flowra.data.repository.ExpenseRepository
import com.flowra.flowra.data.repository.StudyLockRepository
import com.flowra.flowra.data.repository.TaskDashboardSnapshot
import com.flowra.flowra.data.repository.TaskRepository
import com.flowra.flowra.domain.model.AppSettings
import com.flowra.flowra.domain.model.PermissionStatus
import com.flowra.flowra.domain.model.StudyLockLiveState
import com.flowra.flowra.domain.scheduler.TaskNotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

data class HomeUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val taskDashboard: TaskDashboardSnapshot = TaskDashboardSnapshot(),
    val expenseDashboard: ExpenseDashboardSnapshot = ExpenseDashboardSnapshot(),
    val studyLockLiveState: StudyLockLiveState = StudyLockLiveState(),
    val blockedAppsCount: Int = 0,
    val permissions: PermissionStatus = PermissionStatus(),
    val availableUpdate: AppUpdateInfo? = null,
    val now: LocalDateTime = LocalDateTime.now(),
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val expenseRepository: ExpenseRepository,
    private val studyLockRepository: StudyLockRepository,
    private val settingsManager: SettingsManager,
    private val notificationScheduler: TaskNotificationScheduler,
    private val appUpdateManager: AppUpdateManager,
) : ViewModel() {

    private val isLoading = MutableStateFlow(true)
    private val isRefreshing = MutableStateFlow(false)
    private val clockTick = MutableStateFlow(LocalDateTime.now())

    val uiState: StateFlow<HomeUiState> = combine(
        isLoading,
        isRefreshing,
        settingsManager.settingsFlow,
        taskRepository.dashboard,
        expenseRepository.dashboard,
        studyLockRepository.liveState,
        studyLockRepository.blockedApps,
        studyLockRepository.permissions,
        appUpdateManager.availableUpdate,
        clockTick,
    ) { values ->
        val loading = values[0] as Boolean
        val refreshing = values[1] as Boolean
        val settings = values[2] as AppSettings
        val taskDash = values[3] as TaskDashboardSnapshot
        val expenseDash = values[4] as ExpenseDashboardSnapshot
        val lockState = values[5] as StudyLockLiveState
        val blockedApps = values[6] as List<*>
        val perms = values[7] as PermissionStatus
        val update = values[8] as AppUpdateInfo?
        val now = values[9] as LocalDateTime

        val activeBlockedCount = blockedApps
            .filterIsInstance<com.flowra.flowra.domain.model.BlockedApp>()
            .count { it.isBlocked }

        HomeUiState(
            isLoading = loading,
            isRefreshing = refreshing,
            settings = settings,
            taskDashboard = taskDash,
            expenseDashboard = expenseDash,
            studyLockLiveState = lockState,
            blockedAppsCount = activeBlockedCount,
            permissions = perms,
            availableUpdate = update,
            now = now,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HomeUiState(),
    )

    fun triggerUpdatePrompt() {
        appUpdateManager.checkForUpdates(manual = true)
    }

    init {
        loadData(initial = true)
        startPeriodicTickers()
    }

    private fun startPeriodicTickers() {
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                refreshSilent()
            }
        }
        viewModelScope.launch {
            while (true) {
                delay(1_000L)
                clockTick.value = LocalDateTime.now()
            }
        }
    }

    fun loadData(initial: Boolean = false) {
        viewModelScope.launch {
            if (initial) isLoading.value = true else isRefreshing.value = true
            runCatching {
                taskRepository.refreshDashboard()
                expenseRepository.refreshAll()
                studyLockRepository.loadBlockedApps()
                studyLockRepository.checkPermissions()
                clockTick.value = LocalDateTime.now()
            }
            isLoading.value = false
            isRefreshing.value = false
        }
    }

    fun refreshSilent() {
        viewModelScope.launch {
            runCatching {
                taskRepository.refreshDashboard()
                expenseRepository.refreshAll()
                studyLockRepository.loadBlockedApps()
                studyLockRepository.checkPermissions()
                clockTick.value = LocalDateTime.now()
            }
        }
    }

    fun refreshPermissionsAndReschedule() {
        viewModelScope.launch {
            studyLockRepository.checkPermissions()
            val upcoming = taskRepository.getAllFutureActiveTasks()
            notificationScheduler.rescheduleAllNotifications(
                futureTasks = upcoming,
                preAlertEnabled = settingsManager.preAlertEnabled,
                preAlertMinutes = settingsManager.preAlertMinutes,
            )
        }
    }

    fun startTask(taskId: Int) {
        viewModelScope.launch {
            taskRepository.startTask(taskId)
            taskRepository.refreshDashboard()
        }
    }

    fun completeTask(taskId: Int) {
        viewModelScope.launch {
            taskRepository.completeTask(taskId)
            notificationScheduler.cancelTaskNotification(taskId)
            taskRepository.refreshDashboard()
        }
    }

    fun openExactAlarmSettings() {
        studyLockRepository.openExactAlarmSettings()
    }

    fun openNotificationSettings() {
        studyLockRepository.openNotificationSettings()
    }
}
