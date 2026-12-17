package com.flowra.flowra.domain.scheduler

import com.flowra.flowra.domain.model.Task

interface TaskNotificationScheduler {
    fun ensureChannelsCreated()
    fun scheduleTaskNotification(task: Task)
    fun schedulePreAlert(task: Task, minutesBefore: Int)
    fun snoozeNotification(task: Task, minutes: Int)
    fun showBudgetWarning(category: String, spent: Double, limit: Double, symbol: String)
    fun cancelTaskNotification(taskId: Int)
    fun cancelAllNotifications()
    suspend fun rescheduleAllNotifications(
        futureTasks: List<Task>,
        preAlertEnabled: Boolean,
        preAlertMinutes: Int,
    )
}
