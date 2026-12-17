package com.flowra.flowra.ui.screens.timetable

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.data.repository.StudyLockRepository
import com.flowra.flowra.data.repository.TaskRepository
import com.flowra.flowra.domain.model.PermissionStatus
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.domain.scheduler.TaskNotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class TimetableUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val selectedSubject: String = "All",
    val dayTasks: List<Task> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val permissions: PermissionStatus = PermissionStatus(),
) {
    val filteredTasks: List<Task>
        get() = if (selectedSubject == "All") {
            dayTasks
        } else {
            dayTasks.filter { it.subject == selectedSubject }
        }

    val completedCount: Int get() = dayTasks.count { it.isCompleted }
    val totalCount: Int get() = dayTasks.size
    val completionPercent: Int
        get() = if (totalCount > 0) ((completedCount.toDouble() / totalCount) * 100).toInt() else 0
}

@HiltViewModel
class TimetableViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val studyLockRepository: StudyLockRepository,
    private val settingsManager: SettingsManager,
    private val notificationScheduler: TaskNotificationScheduler,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now())
    private val selectedSubject = MutableStateFlow("All")
    private val dayTasks = MutableStateFlow<List<Task>>(emptyList())
    private val isLoading = MutableStateFlow(true)
    private val isRefreshing = MutableStateFlow(false)

    val uiState: StateFlow<TimetableUiState> = combine(
        selectedDate,
        selectedSubject,
        dayTasks,
        isLoading,
        isRefreshing,
        studyLockRepository.permissions,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        TimetableUiState(
            selectedDate = values[0] as LocalDate,
            selectedSubject = values[1] as String,
            dayTasks = values[2] as List<Task>,
            isLoading = values[3] as Boolean,
            isRefreshing = values[4] as Boolean,
            permissions = values[5] as PermissionStatus,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TimetableUiState(),
    )

    init {
        loadTasksForDate(selectedDate.value, initial = true)
    }

    fun selectDate(date: LocalDate) {
        selectedDate.value = date
        loadTasksForDate(date, initial = true)
    }

    fun selectSubject(subject: String) {
        selectedSubject.value = subject
    }

    fun refresh(isPullRefresh: Boolean = false) {
        loadTasksForDate(selectedDate.value, initial = false, isPullRefresh = isPullRefresh)
    }

    fun loadTasksForDate(
        date: LocalDate = selectedDate.value,
        initial: Boolean = false,
        isPullRefresh: Boolean = false,
    ) {
        viewModelScope.launch {
            if (isPullRefresh) isRefreshing.value = true else if (initial) isLoading.value = true
            runCatching {
                studyLockRepository.checkPermissions()
                val formatted = DateTimeHelper.formatDateForDb(date)
                dayTasks.value = taskRepository.getTasksForDate(formatted)
            }
            isLoading.value = false
            isRefreshing.value = false
        }
    }

    fun startTask(taskId: Int) {
        viewModelScope.launch {
            taskRepository.startTask(taskId)
            taskRepository.refreshDashboard()
            loadTasksForDate(selectedDate.value)
        }
    }

    fun completeTask(taskId: Int) {
        viewModelScope.launch {
            taskRepository.completeTask(taskId)
            notificationScheduler.cancelTaskNotification(taskId)
            taskRepository.refreshDashboard()
            loadTasksForDate(selectedDate.value)
        }
    }

    fun deleteTask(taskId: Int) {
        viewModelScope.launch {
            notificationScheduler.cancelTaskNotification(taskId)
            taskRepository.deleteTask(taskId)
            taskRepository.refreshDashboard()
            loadTasksForDate(selectedDate.value)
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

    fun openExactAlarmSettings() {
        studyLockRepository.openExactAlarmSettings()
    }

    fun openNotificationSettings() {
        studyLockRepository.openNotificationSettings()
    }
}
