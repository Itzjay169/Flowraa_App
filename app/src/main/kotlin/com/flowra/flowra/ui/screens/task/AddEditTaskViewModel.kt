package com.flowra.flowra.ui.screens.task

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.core.util.ValidationHelper
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.data.repository.StudyLockRepository
import com.flowra.flowra.data.repository.TaskRepository
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.domain.scheduler.TaskNotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

data class AddEditTaskUiState(
    val editingTaskId: Int? = null,
    val existingStatus: String = AppConstants.STATUS_UPCOMING,
    val existingCreatedAt: String? = null,
    val title: String = "",
    val titleError: String? = null,
    val subject: String = AppConstants.taskSubjects.first(),
    val availableSubjects: List<String> = AppConstants.taskSubjects,
    val date: LocalDate = LocalDate.now(),
    val startTime: LocalTime = LocalTime.now().withSecond(0).withNano(0),
    val endTime: LocalTime = LocalTime.now().plusHours(1).withSecond(0).withNano(0),
    val repeatType: String = "Once",
    val customDays: Set<Int> = emptySet(),
    val priority: String = "Normal",
    val notificationType: String = "Sound + vibration",
    val enableStudyLock: Boolean = false,
    val notes: String = "",
    val isSaving: Boolean = false,
    val overlappingTasks: List<Task>? = null,
    val userRole: String = AppConstants.ROLE_STUDENT,
) {
    val isEditing: Boolean get() = editingTaskId != null && editingTaskId > 0
}

sealed interface AddEditTaskEvent {
    data class ShowMessage(val message: String) : AddEditTaskEvent
    data class Saved(val message: String) : AddEditTaskEvent
    data object Deleted : AddEditTaskEvent
}

@HiltViewModel
class AddEditTaskViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val settingsManager: SettingsManager,
    private val studyLockRepository: StudyLockRepository,
    private val notificationScheduler: TaskNotificationScheduler,
) : ViewModel() {

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<AddEditTaskUiState> = _uiState.asStateFlow()

    private val _events = MutableStateFlow<AddEditTaskEvent?>(null)
    val events: StateFlow<AddEditTaskEvent?> = _events.asStateFlow()

    private var initializedKey: String? = null

    private fun createInitialState(): AddEditTaskUiState {
        val role = settingsManager.userRole
        val roleSubjects = AppConstants.getTaskSubjectsForRole(role)
        val now = LocalTime.now().withSecond(0).withNano(0)
        return AddEditTaskUiState(
            userRole = role,
            availableSubjects = roleSubjects,
            subject = roleSubjects.firstOrNull() ?: AppConstants.taskSubjects.first(),
            startTime = now,
            endTime = now.plusHours(1),
        )
    }

    fun initialize(taskId: Int?, initialDate: String?) {
        val key = "${taskId ?: -1}_${initialDate ?: ""}"
        if (initializedKey == key) return
        initializedKey = key

        val role = settingsManager.userRole
        val roleSubjects = AppConstants.getTaskSubjectsForRole(role)

        if (taskId != null && taskId > 0) {
            viewModelScope.launch {
                val task = taskRepository.getTaskById(taskId)
                if (task != null) {
                    val subjectVal = task.subject ?: roleSubjects.first()
                    val fullSubjects = if (roleSubjects.contains(subjectVal)) {
                        roleSubjects
                    } else {
                        listOf(subjectVal) + roleSubjects
                    }
                    val parsedDate = runCatching { DateTimeHelper.parseDateFromDb(task.date) }
                        .getOrElse { LocalDate.now() }
                    val sParts = task.startTime.split(":")
                    val eParts = task.endTime.split(":")
                    val sTime = LocalTime.of(sParts[0].toInt(), sParts[1].toInt())
                    val eTime = LocalTime.of(eParts[0].toInt(), eParts[1].toInt())
                    val days = task.repeatDays
                        ?.split(",")
                        ?.mapNotNull { it.trim().toIntOrNull() }
                        ?.filter { it > 0 }
                        ?.toSet()
                        ?: emptySet()

                    _uiState.value = AddEditTaskUiState(
                        editingTaskId = task.id,
                        existingStatus = task.status,
                        existingCreatedAt = task.createdAt,
                        title = task.title,
                        subject = subjectVal,
                        availableSubjects = fullSubjects,
                        date = parsedDate,
                        startTime = sTime,
                        endTime = eTime,
                        repeatType = task.repeatType,
                        customDays = days,
                        priority = task.priority,
                        notificationType = task.notificationType,
                        enableStudyLock = task.enableStudyLock,
                        notes = task.notes ?: "",
                        userRole = role,
                    )
                }
            }
        } else {
            val parsedDate = if (!initialDate.isNullOrEmpty()) {
                runCatching { DateTimeHelper.parseDateFromDb(initialDate) }.getOrElse { LocalDate.now() }
            } else {
                LocalDate.now()
            }
            val now = LocalTime.now().withSecond(0).withNano(0)
            _uiState.value = AddEditTaskUiState(
                userRole = role,
                availableSubjects = roleSubjects,
                subject = roleSubjects.firstOrNull() ?: AppConstants.taskSubjects.first(),
                date = parsedDate,
                startTime = now,
                endTime = now.plusHours(1),
            )
        }
    }

    fun consumeEvent() {
        _events.value = null
    }

    fun updateTitle(value: String) {
        _uiState.update { it.copy(title = value, titleError = null) }
    }

    fun updateSubject(subject: String) {
        _uiState.update { state ->
            val keepLock = if (AppConstants.studyLockSubjects.contains(subject)) {
                state.enableStudyLock
            } else {
                false
            }
            state.copy(subject = subject, enableStudyLock = keepLock)
        }
    }

    fun updateStudyLock(enabled: Boolean) {
        _uiState.update { it.copy(enableStudyLock = enabled) }
    }

    fun updateDate(date: LocalDate) {
        _uiState.update { it.copy(date = date) }
    }

    fun updateStartTime(time: LocalTime) {
        _uiState.update { it.copy(startTime = time) }
    }

    fun updateEndTime(time: LocalTime) {
        _uiState.update { it.copy(endTime = time) }
    }

    fun updateRepeatType(repeatType: String) {
        _uiState.update { it.copy(repeatType = repeatType) }
    }

    fun toggleCustomDay(day: Int) {
        _uiState.update { state ->
            val next = if (state.customDays.contains(day)) {
                state.customDays - day
            } else {
                state.customDays + day
            }
            state.copy(customDays = next)
        }
    }

    fun updatePriority(priority: String) {
        _uiState.update { it.copy(priority = priority) }
    }

    fun updateNotificationType(type: String) {
        _uiState.update { it.copy(notificationType = type) }
    }

    fun updateNotes(notes: String) {
        _uiState.update { it.copy(notes = notes) }
    }

    fun dismissOverlapDialog() {
        _uiState.update { it.copy(overlappingTasks = null, isSaving = false) }
    }

    fun saveTask(forceOverlap: Boolean = false) {
        val state = _uiState.value
        val titleValidation = ValidationHelper.validateRequired(state.title, "Task title")
        if (titleValidation != null) {
            _uiState.update { it.copy(titleError = titleValidation) }
            return
        }

        val startDt = LocalDateTime.of(state.date, state.startTime)
        val endDt = LocalDateTime.of(state.date, state.endTime)
        if (!endDt.isAfter(startDt)) {
            _events.value = AddEditTaskEvent.ShowMessage("End time must be after start time")
            return
        }

        val nowIso = LocalDateTime.now().toString()
        val candidate = Task(
            id = state.editingTaskId,
            title = state.title.trim(),
            subject = state.subject,
            startTime = DateTimeHelper.formatTimeForDb(state.startTime),
            endTime = DateTimeHelper.formatTimeForDb(state.endTime),
            date = DateTimeHelper.formatDateForDb(state.date),
            repeatType = state.repeatType,
            repeatDays = if (state.repeatType == "Custom") {
                state.customDays.sorted().joinToString(",")
            } else null,
            priority = state.priority,
            notificationType = state.notificationType,
            notes = state.notes.trim().ifEmpty { null },
            status = state.existingStatus,
            createdAt = state.existingCreatedAt ?: nowIso,
            updatedAt = nowIso,
            enableStudyLock = state.enableStudyLock,
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, overlappingTasks = null) }
            if (!forceOverlap) {
                val overlaps = taskRepository.checkOverlaps(candidate)
                if (overlaps.isNotEmpty()) {
                    _uiState.update { it.copy(isSaving = false, overlappingTasks = overlaps) }
                    return@launch
                }
            }

            if (state.isEditing) {
                taskRepository.updateTask(candidate)
                candidate.id?.let { id ->
                    notificationScheduler.cancelTaskNotification(id)
                    if (candidate.isUpcoming) {
                        notificationScheduler.scheduleTaskNotification(candidate)
                        if (settingsManager.preAlertEnabled) {
                            notificationScheduler.schedulePreAlert(candidate, settingsManager.preAlertMinutes)
                        }
                    }
                }
                taskRepository.refreshDashboard()
                _uiState.update { it.copy(isSaving = false) }
                _events.value = AddEditTaskEvent.Saved("Task updated")
            } else {
                val savedTask = taskRepository.insertTask(candidate)
                notificationScheduler.scheduleTaskNotification(savedTask)
                if (settingsManager.preAlertEnabled) {
                    notificationScheduler.schedulePreAlert(savedTask, settingsManager.preAlertMinutes)
                }
                if (state.repeatType != "Once") {
                    val recurring = taskRepository.generateAndInsertRecurringInstances(savedTask, 30, nowIso)
                    recurring.forEach { instance ->
                        notificationScheduler.scheduleTaskNotification(instance)
                        if (settingsManager.preAlertEnabled) {
                            notificationScheduler.schedulePreAlert(instance, settingsManager.preAlertMinutes)
                        }
                    }
                }
                taskRepository.refreshDashboard()
                _uiState.update { it.copy(isSaving = false) }
                _events.value = AddEditTaskEvent.Saved("Task added")
            }
        }
    }

    fun deleteTask() {
        val taskId = _uiState.value.editingTaskId ?: return
        viewModelScope.launch {
            notificationScheduler.cancelTaskNotification(taskId)
            taskRepository.deleteTask(taskId)
            taskRepository.refreshDashboard()
            _events.value = AddEditTaskEvent.Deleted
        }
    }

    fun needsNotificationPermission(): Boolean =
        _uiState.value.notificationType != "Silent popup" &&
            !studyLockRepository.checkPermissions().notification

    fun needsExactAlarmPermission(): Boolean =
        _uiState.value.notificationType == "Alarm-style reminder" &&
            !studyLockRepository.checkPermissions().exactAlarm

    fun openExactAlarmSettingsIfNeeded() {
        if (needsExactAlarmPermission()) {
            studyLockRepository.openExactAlarmSettings()
        }
    }
}
