package com.flowra.flowra.platform.notification

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.di.FlowraaEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives exact/inexact AlarmManager broadcasts for scheduled task reminders,
 * pre-alerts, Study Lock prompts, and snoozed reminders.
 */
class TaskAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val src = intent ?: return
        val taskId = src.getIntExtra(AndroidTaskNotificationScheduler.EXTRA_TASK_ID, -1)
        if (taskId <= 0) return

        val kind = src.getStringExtra(AndroidTaskNotificationScheduler.EXTRA_ALARM_KIND)
            ?: AndroidTaskNotificationScheduler.KIND_TASK_REMINDER
        val fallbackSpec = AlarmNotificationSpec(
            taskId = taskId,
            title = src.getStringExtra(AndroidTaskNotificationScheduler.EXTRA_TASK_TITLE) ?: "Task",
            startTime = src.getStringExtra(AndroidTaskNotificationScheduler.EXTRA_START_TIME) ?: "",
            endTime = src.getStringExtra(AndroidTaskNotificationScheduler.EXTRA_END_TIME) ?: "",
            durationMinutes = src.getIntExtra(AndroidTaskNotificationScheduler.EXTRA_DURATION_MINUTES, 25),
            priority = src.getStringExtra(AndroidTaskNotificationScheduler.EXTRA_PRIORITY) ?: "Normal",
            notificationType = src.getStringExtra(AndroidTaskNotificationScheduler.EXTRA_NOTIFICATION_TYPE)
                ?: "Sound + vibration",
            enableStudyLock = src.getBooleanExtra(AndroidTaskNotificationScheduler.EXTRA_ENABLE_STUDY_LOCK, false),
            kind = kind,
            preAlertMinutes = src.getIntExtra(
                AndroidTaskNotificationScheduler.EXTRA_PRE_ALERT_MINUTES,
                AppConstants.DEFAULT_PRE_ALERT_MINUTES,
            ),
        )

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                AndroidTaskNotificationScheduler.createNotificationChannels(nm)

                val specToShow = runCatching {
                    val entryPoint = EntryPointAccessors.fromApplication(
                        appContext,
                        FlowraaEntryPoint::class.java,
                    )
                    val freshTask = entryPoint.taskRepository().getTaskById(taskId)
                    when {
                        freshTask == null -> null
                        freshTask.isCompleted || freshTask.isSkipped || freshTask.isMissed -> null
                        else -> fallbackSpec.copy(
                            title = freshTask.title,
                            startTime = freshTask.startTime,
                            endTime = freshTask.endTime,
                            durationMinutes = freshTask.durationMinutes,
                            priority = freshTask.priority,
                            notificationType = freshTask.notificationType,
                            enableStudyLock = if (kind == AndroidTaskNotificationScheduler.KIND_SNOOZED) {
                                false
                            } else {
                                freshTask.enableStudyLock
                            },
                        )
                    }
                }.getOrElse { fallbackSpec }

                if (specToShow != null) {
                    val (notifId, notification) = AndroidTaskNotificationScheduler.buildNotificationForSpec(
                        context = appContext,
                        spec = specToShow,
                    )
                    AndroidTaskNotificationScheduler.postNotificationSafely(
                        context = appContext,
                        notificationId = notifId,
                        notification = notification,
                    )
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error handling task alarm for $taskId: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "TaskAlarmReceiver"
    }
}
