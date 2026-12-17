package com.flowra.flowra.platform.notification

import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.domain.scheduler.TaskNotificationScheduler
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Placeholder scheduler bound until Step 4d replaces it with the full AlarmManager implementation.
 */
@Singleton
class DefaultTaskNotificationScheduler @Inject constructor() : TaskNotificationScheduler {
    override fun ensureChannelsCreated() = Unit
    override fun scheduleTaskNotification(task: Task) = Unit
    override fun schedulePreAlert(task: Task, minutesBefore: Int) = Unit
    override fun snoozeNotification(task: Task, minutes: Int) = Unit
    override fun showBudgetWarning(category: String, spent: Double, limit: Double, symbol: String) = Unit
    override fun cancelTaskNotification(taskId: Int) = Unit
    override fun cancelAllNotifications() = Unit
    override suspend fun rescheduleAllNotifications(
        futureTasks: List<Task>,
        preAlertEnabled: Boolean,
        preAlertMinutes: Int,
    ) = Unit
}
