package com.flowra.flowra.platform.notification

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.flowra.flowra.di.FlowraaEntryPoint
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Handles inline task notification actions ("Start Now", "Snooze 10m", "Done")
 * completely in the background without opening the main Activity.
 */
class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1)
        if (taskId <= 0) return

        val appContext = context.applicationContext
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(taskId)

        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    FlowraaEntryPoint::class.java,
                )
                val taskRepository = entryPoint.taskRepository()
                val scheduler = entryPoint.notificationScheduler()

                when (action) {
                    ACTION_START_NOW -> {
                        taskRepository.startTask(taskId)
                        taskRepository.refreshDashboard()
                    }

                    ACTION_SNOOZE_10 -> {
                        val task = taskRepository.getTaskById(taskId)
                        if (task != null) {
                            scheduler.snoozeNotification(task, DEFAULT_SNOOZE_MINUTES)
                        }
                    }

                    ACTION_DONE -> {
                        taskRepository.completeTask(taskId)
                        scheduler.cancelTaskNotification(taskId)
                        taskRepository.refreshDashboard()
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed handling notification action $action for task $taskId: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "NotifActionReceiver"
        const val DEFAULT_SNOOZE_MINUTES = 10

        const val ACTION_START_NOW = "com.flowra.flowra.ACTION_TASK_START_NOW"
        const val ACTION_SNOOZE_10 = "com.flowra.flowra.ACTION_TASK_SNOOZE_10"
        const val ACTION_DONE = "com.flowra.flowra.ACTION_TASK_DONE"
        const val EXTRA_TASK_ID = "task_id"
    }
}
