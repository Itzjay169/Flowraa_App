package com.flowra.flowra.data.repository

import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.core.util.StudyStreakCalculator
import com.flowra.flowra.core.util.TaskRecurrenceHelper
import com.flowra.flowra.data.local.dao.TaskDao
import com.flowra.flowra.data.local.entity.TaskEntity
import com.flowra.flowra.domain.model.StudyStreakStats
import com.flowra.flowra.domain.model.Task
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

data class TaskDashboardSnapshot(
    val todayTasks: List<Task> = emptyList(),
    val nextTask: Task? = null,
    val todayStats: Map<String, Int> = emptyMap(),
    val monthStats: Map<String, Int> = emptyMap(),
    val streakStats: StudyStreakStats = StudyStreakStats(),
) {
    val todayTotal: Int get() = todayStats.values.sum()
    val todayCompleted: Int get() = todayStats[AppConstants.STATUS_COMPLETED] ?: 0
    val todayMissed: Int get() = todayStats[AppConstants.STATUS_MISSED] ?: 0
    val todayCompletionRate: Double get() = if (todayTotal > 0) todayCompleted.toDouble() / todayTotal else 0.0
    val monthTotal: Int get() = monthStats.values.sum()
    val monthCompleted: Int get() = monthStats[AppConstants.STATUS_COMPLETED] ?: 0
}

@Singleton
class TaskRepository @Inject constructor(
    private val taskDao: TaskDao,
) {
    private val _dashboard = MutableStateFlow(TaskDashboardSnapshot())
    val dashboard: StateFlow<TaskDashboardSnapshot> = _dashboard.asStateFlow()

    suspend fun refreshDashboard(now: LocalDateTime = LocalDateTime.now()): TaskDashboardSnapshot {
        markOverdueTasks(now)

        val todayStr = DateTimeHelper.formatDateForDb(now)
        var todayTasks = taskDao.getByDate(todayStr).map { it.toDomain() }

        // Auto-promote Upcoming tasks currently in progress to Running
        for (task in todayTasks) {
            if (task.isUpcoming && !task.startDateTime.isAfter(now) && task.endDateTime.isAfter(now)) {
                task.id?.let { id ->
                    taskDao.updateStatus(id, AppConstants.STATUS_RUNNING, now.toString())
                }
            }
        }

        todayTasks = taskDao.getByDate(todayStr).map { it.toDomain() }
        val todayStats = taskDao.getStatsForDate(todayStr).associate { it.status to it.count }
        val monthStr = DateTimeHelper.formatMonthForDb(now.toLocalDate())
        val monthStats = taskDao.getStatsForMonth("$monthStr%").associate { it.status to it.count }
        val streakStats = getStudyStreakStats(now.toLocalDate())
        val nextTask = findNextTask(todayTasks, now)

        val snapshot = TaskDashboardSnapshot(
            todayTasks = todayTasks,
            nextTask = nextTask,
            todayStats = todayStats,
            monthStats = monthStats,
            streakStats = streakStats,
        )
        _dashboard.value = snapshot
        return snapshot
    }

    fun observeTasksForDate(date: String): Flow<List<Task>> =
        taskDao.observeByDate(date).map { list -> list.map { it.toDomain() } }

    suspend fun getTasksForDate(date: String): List<Task> =
        taskDao.getByDate(date).map { it.toDomain() }

    suspend fun getTasksByDateRange(startDate: String, endDate: String): List<Task> =
        taskDao.getByDateRange(startDate, endDate).map { it.toDomain() }

    suspend fun getUpcomingTasks(today: LocalDate = LocalDate.now()): List<Task> =
        taskDao.getUpcomingTasks(DateTimeHelper.formatDateForDb(today)).map { it.toDomain() }

    suspend fun getAllFutureActiveTasks(today: LocalDate = LocalDate.now()): List<Task> =
        taskDao.getAllFutureActiveTasks(DateTimeHelper.formatDateForDb(today)).map { it.toDomain() }

    suspend fun getAllTasks(): List<Task> =
        taskDao.getAll().map { it.toDomain() }

    suspend fun getTaskById(id: Int): Task? =
        taskDao.getById(id)?.toDomain()

    suspend fun insertTask(task: Task): Task {
        val insertedId = taskDao.insert(TaskEntity.fromDomain(task.copy(id = null))).toInt()
        return task.copy(id = insertedId)
    }

    suspend fun updateTask(task: Task): Boolean {
        val updated = taskDao.update(TaskEntity.fromDomain(task))
        return updated > 0
    }

    suspend fun deleteTask(id: Int): Boolean =
        taskDao.deleteById(id) > 0

    suspend fun updateTaskStatus(
        id: Int,
        status: String,
        updatedAt: String = LocalDateTime.now().toString(),
    ): Boolean = taskDao.updateStatus(id, status, updatedAt) > 0

    suspend fun completeTask(id: Int): Boolean =
        updateTaskStatus(id, AppConstants.STATUS_COMPLETED)

    suspend fun skipTask(id: Int): Boolean =
        updateTaskStatus(id, AppConstants.STATUS_SKIPPED)

    suspend fun startTask(id: Int): Boolean =
        updateTaskStatus(id, AppConstants.STATUS_RUNNING)

    suspend fun markOverdueTasks(now: LocalDateTime = LocalDateTime.now()): Int {
        val today = DateTimeHelper.formatDateForDb(now)
        val currentTime = DateTimeHelper.formatTimeForDb(now)
        return taskDao.markOverdueTasks(today, currentTime, now.toString())
    }

    suspend fun checkOverlaps(candidate: Task): List<Task> {
        val dayTasks = getTasksForDate(candidate.date)
        return dayTasks.filter { existing -> existing.id != candidate.id && existing.overlapsWith(candidate) }
    }

    suspend fun generateAndInsertRecurringInstances(
        baseTask: Task,
        daysAhead: Int = 30,
        nowIso: String = LocalDateTime.now().toString(),
    ): List<Task> {
        val instances = TaskRecurrenceHelper.generateRecurringInstances(baseTask, daysAhead, nowIso)
        return instances.map { insertTask(it) }
    }

    suspend fun getStudyStreakStats(today: LocalDate = LocalDate.now()): StudyStreakStats {
        val datesDesc = taskDao.getDistinctCompletedDatesDesc()
        val completedTasks = taskDao.getCompletedTasks().map { it.toDomain() }
        return StudyStreakCalculator.calculate(datesDesc, completedTasks, today)
    }

    suspend fun getTaskStatsForMonth(month: String): Map<String, Int> =
        taskDao.getStatsForMonth("$month%").associate { it.status to it.count }

    companion object {
        fun findNextTask(todayTasks: List<Task>, now: LocalDateTime = LocalDateTime.now()): Task? {
            val upcoming = todayTasks.firstOrNull { it.isUpcoming && it.startDateTime.isAfter(now) }
            if (upcoming != null) return upcoming
            return todayTasks.firstOrNull { it.isRunning }
        }
    }
}
