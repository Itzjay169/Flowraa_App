package com.flowra.flowra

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
 * Handles Study Lock notification actions:
 * - Accept & Start Study Lock
 * - Reject / Skip Study Lock
 * - End Active Study Lock
 */
class StudyLockActionReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "StudyLockReceiver"
        const val ACTION_ACCEPT_LOCK = "com.flowra.flowra.ACTION_ACCEPT_STUDY_LOCK"
        const val ACTION_REJECT_LOCK = "com.flowra.flowra.ACTION_REJECT_STUDY_LOCK"
        const val ACTION_END_LOCK = "com.flowra.flowra.ACTION_END_STUDY_LOCK"

        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TASK_TITLE = "task_title"
        const val EXTRA_DURATION_MINUTES = "duration_minutes"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        Log.d(TAG, "Received action: $action")

        val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        if (notifId != -1) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(notifId)
        }

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        when (action) {
            ACTION_ACCEPT_LOCK -> {
                val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1).takeIf { it != -1 }
                val taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE) ?: "Study Session"
                val duration = intent.getIntExtra(EXTRA_DURATION_MINUTES, 25)

                Log.d(TAG, "Accepted Study Lock for task: $taskTitle ($duration min)")
                StudyLockManager.startLock(appContext, taskId, taskTitle, duration)

                scope.launch {
                    try {
                        val ep = EntryPointAccessors.fromApplication(appContext, FlowraaEntryPoint::class.java)
                        if (taskId != null) {
                            ep.taskRepository().updateTaskStatus(taskId, AppConstants.STATUS_RUNNING)
                        }
                        ep.studyLockRepository().recordAcceptedSession(taskId, taskTitle, duration)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed persisting accepted lock session: ${e.message}")
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_REJECT_LOCK -> {
                val taskId = intent.getIntExtra(EXTRA_TASK_ID, -1).takeIf { it != -1 }
                val taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE) ?: "Study Session"
                val duration = intent.getIntExtra(EXTRA_DURATION_MINUTES, 25)

                Log.d(TAG, "Rejected Study Lock for task: $taskTitle")
                scope.launch {
                    try {
                        val ep = EntryPointAccessors.fromApplication(appContext, FlowraaEntryPoint::class.java)
                        ep.studyLockRepository().recordSkippedSession(taskId, taskTitle, duration)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed persisting skipped lock session: ${e.message}")
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            ACTION_END_LOCK -> {
                Log.d(TAG, "Ending active Study Lock via notification action")
                StudyLockManager.stopLock(appContext, endedEarly = true)
                pendingResult.finish()
            }

            else -> pendingResult.finish()
        }
    }
}
