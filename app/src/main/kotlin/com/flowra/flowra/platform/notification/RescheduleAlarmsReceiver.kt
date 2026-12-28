package com.flowra.flowra.platform.notification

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
 * Reschedules all future task alarms after device reboot, app update,
 * system time adjustment, timezone change, or locale change.
 */
class RescheduleAlarmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    FlowraaEntryPoint::class.java,
                )
                val settings = entryPoint.settingsManager()
                val futureTasks = entryPoint.taskRepository().getAllFutureActiveTasks()
                entryPoint.notificationScheduler().rescheduleAllNotifications(
                    futureTasks = futureTasks,
                    preAlertEnabled = settings.preAlertEnabled,
                    preAlertMinutes = settings.preAlertMinutes,
                )
                Log.d(TAG, "Rescheduled ${futureTasks.size} future tasks after $action")
            } catch (e: Exception) {
                Log.e(TAG, "Failed rescheduling alarms on $action: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "RescheduleAlarms"
        val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            "android.intent.action.QUICKBOOT_POWERON",
            "com.htc.intent.action.QUICKBOOT_POWERON",
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_LOCALE_CHANGED,
            "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED",
        )
    }
}
