package com.flowra.flowra.ui.screens.focus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.data.repository.TaskRepository
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.domain.scheduler.TaskNotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class StudyFocusUiState(
    val selectedMinutes: Int = 25,
    val customMinutes: Int? = null,
    val remainingSeconds: Int = 25 * 60,
    val isRunning: Boolean = false,
    val selectedTask: Task? = null,
    val availableTasks: List<Task> = emptyList(),
    val quoteIndex: Int = 0,
    val completionSummary: FocusCompletionSummary? = null,
) {
    val totalSeconds: Int get() = selectedMinutes * 60
    val progress: Float
        get() = if (totalSeconds > 0) {
            (1f - remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    val canCompleteEarly: Boolean get() = isRunning || remainingSeconds < totalSeconds
    val currentQuote: String get() = FOCUS_QUOTES[quoteIndex % FOCUS_QUOTES.size]
    val formattedRemainingTime: String
        get() {
            val m = remainingSeconds / 60
            val s = remainingSeconds % 60
            return "%02d:%02d".format(m, s)
        }

    companion object {
        val PRESET_MINUTES = listOf(25, 45, 60, 5, 15)
        val CUSTOM_QUICK_PRESETS = listOf(10, 20, 30, 90, 120)
        val FOCUS_QUOTES = listOf(
            "Deep focus produces outstanding results.",
            "Small consistent efforts lead to massive success.",
            "Put your phone on silent and own this focus session.",
            "Discipline is choosing between what you want now and what you want most.",
            "One focused hour is worth three distracted hours.",
        )
    }
}

data class FocusCompletionSummary(
    val title: String,
    val subtitle: String,
    val durationMinutes: Int,
)

@HiltViewModel
class StudyFocusViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val notificationScheduler: TaskNotificationScheduler,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StudyFocusUiState())
    val uiState: StateFlow<StudyFocusUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var initializedTaskId: Int? = Int.MIN_VALUE

    fun initialize(taskId: Int?) {
        if (initializedTaskId == taskId) return
        initializedTaskId = taskId

        viewModelScope.launch {
            val todayStr = DateTimeHelper.formatDateForDb(LocalDate.now())
            val todayActive = taskRepository.getTasksForDate(todayStr)
                .filter { !it.isCompleted && !it.isSkipped }
            val preselected = if (taskId != null && taskId > 0) {
                taskRepository.getTaskById(taskId)
            } else {
                null
            }
            val merged = if (preselected != null && todayActive.none { it.id == preselected.id }) {
                listOf(preselected) + todayActive
            } else {
                todayActive
            }
            _uiState.update { state ->
                state.copy(
                    availableTasks = merged,
                    selectedTask = preselected ?: state.selectedTask,
                )
            }
        }
    }

    fun selectTask(task: Task?) {
        if (_uiState.value.isRunning) return
        _uiState.update { it.copy(selectedTask = task) }
    }

    fun selectPreset(minutes: Int) {
        if (_uiState.value.isRunning) return
        _uiState.update { state ->
            state.copy(
                selectedMinutes = minutes,
                customMinutes = null,
                remainingSeconds = minutes * 60,
                quoteIndex = (state.quoteIndex + 1) % StudyFocusUiState.FOCUS_QUOTES.size,
            )
        }
    }

    fun setCustomMinutes(minutes: Int) {
        if (_uiState.value.isRunning || minutes <= 0 || minutes > 720) return
        _uiState.update { state ->
            state.copy(
                selectedMinutes = minutes,
                customMinutes = minutes,
                remainingSeconds = minutes * 60,
                quoteIndex = (state.quoteIndex + 1) % StudyFocusUiState.FOCUS_QUOTES.size,
            )
        }
    }

    fun toggleTimer() {
        if (_uiState.value.isRunning) {
            pauseTimer()
        } else {
            startTimer()
        }
    }

    fun startTimer() {
        if (_uiState.value.isRunning) return
        _uiState.update { it.copy(isRunning = true) }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive && _uiState.value.isRunning) {
                delay(1_000L)
                val currentRemaining = _uiState.value.remainingSeconds
                if (currentRemaining > 1) {
                    _uiState.update { it.copy(remainingSeconds = it.remainingSeconds - 1) }
                } else {
                    _uiState.update { it.copy(remainingSeconds = 0) }
                    completeSession()
                    break
                }
            }
        }
    }

    fun pauseTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(isRunning = false) }
    }

    fun resetTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { state ->
            state.copy(
                isRunning = false,
                remainingSeconds = state.selectedMinutes * 60,
            )
        }
    }

    fun completeSession() {
        timerJob?.cancel()
        timerJob = null
        val snapshot = _uiState.value
        _uiState.update { it.copy(isRunning = false) }

        viewModelScope.launch {
            val linked = snapshot.selectedTask
            if (linked?.id != null) {
                taskRepository.completeTask(linked.id)
                notificationScheduler.cancelTaskNotification(linked.id)
                taskRepository.refreshDashboard()
            }

            val subtitle = if (linked != null) {
                "Great job! Finished focus session for \"${linked.title}\"."
            } else {
                "Great job! You completed your ${snapshot.selectedMinutes} minute focus session."
            }

            _uiState.update {
                it.copy(
                    completionSummary = FocusCompletionSummary(
                        title = "Session Completed! 🎉",
                        subtitle = subtitle,
                        durationMinutes = snapshot.selectedMinutes,
                    ),
                )
            }
        }
    }

    fun dismissCompletionDialog() {
        _uiState.update { it.copy(completionSummary = null) }
    }

    override fun onCleared() {
        timerJob?.cancel()
        super.onCleared()
    }
}
