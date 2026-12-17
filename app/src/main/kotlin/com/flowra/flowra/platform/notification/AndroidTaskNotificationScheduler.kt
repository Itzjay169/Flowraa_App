package com.flowra.flowra.platform.notification

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.flowra.flowra.MainActivity
import com.flowra.flowra.R
import com.flowra.flowra.StudyLockActionReceiver
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.domain.scheduler.TaskNotificationScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

data class AlarmNotificationSpec(
    val taskId: Int,
    val title: String,
    val startTime: String,
    val endTime: String,
    val durationMinutes: Int,
    val priority: String = "Normal",
    val notificationType: String = "Sound + vibration",
    val enableStudyLock: Boolean = false,
    val kind: String = AndroidTaskNotificationScheduler.KIND_TASK_REMINDER,
    val preAlertMinutes: Int = AppConstants.DEFAULT_PRE_ALERT_MINUTES,
)

@Singleton
class AndroidTaskNotificationScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : TaskNotificationScheduler {

    override fun ensureChannelsCreated() {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        createNotificationChannels(nm)
    }

    override fun scheduleTaskNotification(task: Task) {
        val id = task.id ?: return
        ensureChannelsCreated()

        val triggerAtMillis = computeScheduledEpochMillis(task.date, task.startTime) ?: return
        if (triggerAtMillis <= System.currentTimeMillis()) return

        val spec = AlarmNotificationSpec(
            taskId = id,
            title = task.title,
            startTime = task.startTime,
            endTime = task.endTime,
            durationMinutes = task.durationMinutes,
            priority = task.priority,
            notificationType = task.notificationType,
            enableStudyLock = task.enableStudyLock,
            kind = KIND_TASK_REMINDER,
        )
        val intent = buildAlarmIntent(context, ACTION_FIRE_TASK_REMINDER, spec)
        scheduleAlarmAt(triggerAtMillis, id, intent)
    }

    override fun schedulePreAlert(task: Task, minutesBefore: Int) {
        val id = task.id ?: return
        ensureChannelsCreated()

        val scheduledMillis = computeScheduledEpochMillis(task.date, task.startTime) ?: return
        val preAlertMillis = scheduledMillis - minutesBefore * 60_000L
        if (preAlertMillis <= System.currentTimeMillis()) return

        val spec = AlarmNotificationSpec(
            taskId = id,
            title = task.title,
            startTime = task.startTime,
            endTime = task.endTime,
            durationMinutes = task.durationMinutes,
            priority = task.priority,
            notificationType = task.notificationType,
            enableStudyLock = task.enableStudyLock,
            kind = KIND_PRE_ALERT,
            preAlertMinutes = minutesBefore,
        )
        val preAlertId = id + AppConstants.PRE_ALERT_NOTIFICATION_OFFSET
        val intent = buildAlarmIntent(context, ACTION_FIRE_PRE_ALERT, spec)
        scheduleAlarmAt(preAlertMillis, preAlertId, intent)
    }

    override fun snoozeNotification(task: Task, minutes: Int) {
        val id = task.id ?: return
        ensureChannelsCreated()
        cancelTaskNotification(id)

        val snoozeMillis = System.currentTimeMillis() + minutes * 60_000L
        val spec = AlarmNotificationSpec(
            taskId = id,
            title = task.title,
            startTime = task.startTime,
            endTime = task.endTime,
            durationMinutes = task.durationMinutes,
            priority = task.priority,
            notificationType = task.notificationType,
            enableStudyLock = false,
            kind = KIND_SNOOZED,
        )
        val intent = buildAlarmIntent(context, ACTION_FIRE_SNOOZED, spec)
        scheduleAlarmAt(snoozeMillis, id, intent)
    }

    override fun showBudgetWarning(category: String, spent: Double, limit: Double, symbol: String) {
        if (limit <= 0.0) return
        ensureChannelsCreated()
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val percentage = ((spent / limit) * 100.0).roundToInt()
        val isOver = spent >= limit
        val title = if (isOver) "🚨 Budget Exceeded!" else "⚠️ Budget Warning"
        val body = if (isOver) {
            "$category: $symbol${spent.roundToInt()} / $symbol${limit.roundToInt()} ($percentage%)"
        } else {
            val remaining = (limit - spent).coerceAtLeast(0.0).roundToInt()
            "$category budget at $percentage% — $symbol$remaining remaining"
        }

        val notifId = (category.hashCode() and 0x0FFFFFFF) + AppConstants.BUDGET_NOTIFICATION_OFFSET
        val notification = NotificationCompat.Builder(context, AppConstants.STUDY_ALERT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setAutoCancel(true)
            .setContentIntent(createLaunchPendingIntent(context, notifId, "budget:$category"))
            .build()

        postNotificationSafely(context, notifId, notification)
    }

    override fun cancelTaskNotification(taskId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        nm.cancel(taskId)
        val preAlertId = taskId + AppConstants.PRE_ALERT_NOTIFICATION_OFFSET
        nm.cancel(preAlertId)

        if (alarmManager != null) {
            cancelAlarmIntent(alarmManager, taskId, ACTION_FIRE_TASK_REMINDER)
            cancelAlarmIntent(alarmManager, taskId, ACTION_FIRE_SNOOZED)
            cancelAlarmIntent(alarmManager, preAlertId, ACTION_FIRE_PRE_ALERT)
        }
        untrackTaskId(taskId)
    }

    override fun cancelAllNotifications() {
        val trackedTaskIds = getTrackedTaskIds().toList()
        trackedTaskIds.forEach { taskId ->
            cancelTaskNotification(taskId)
        }
        // Clear any stray notifications created outside task IDs without disturbing active Study Lock
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.activeNotifications
            .filter { sbn ->
                sbn.id != AppConstants.STUDY_LOCK_ACTIVE_NOTIFICATION_ID &&
                    sbn.id != AppConstants.STUDY_LOCK_COMPLETED_NOTIFICATION_ID
            }
            .forEach { sbn -> nm.cancel(sbn.id) }
    }

    override suspend fun rescheduleAllNotifications(
        futureTasks: List<Task>,
        preAlertEnabled: Boolean,
        preAlertMinutes: Int,
    ) {
        ensureChannelsCreated()
        cancelAllNotifications()

        for (task in futureTasks) {
            if (task.isUpcoming || task.isRunning) {
                scheduleTaskNotification(task)
                if (preAlertEnabled) {
                    schedulePreAlert(task, preAlertMinutes)
                }
            }
        }
    }

    private fun scheduleAlarmAt(triggerAtMillis: Long, requestCode: Int, intent: Intent) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val baseTaskId = intent.getIntExtra(EXTRA_TASK_ID, -1)
        if (baseTaskId > 0) trackTaskId(baseTaskId)

        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm fallback to inexact: ${se.message}")
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }

    private fun cancelAlarmIntent(alarmManager: AlarmManager, requestCode: Int, action: String) {
        val intent = Intent(context, TaskAlarmReceiver::class.java).apply { this.action = action }
        val existing = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun registryPrefs() =
        context.getSharedPreferences(ALARM_REGISTRY_PREFS, Context.MODE_PRIVATE)

    private fun getTrackedTaskIds(): Set<Int> {
        val raw = registryPrefs().getStringSet(KEY_TRACKED_TASK_IDS, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    private fun trackTaskId(taskId: Int) {
        val updated = getTrackedTaskIds().map { it.toString() }.toMutableSet()
        updated.add(taskId.toString())
        registryPrefs().edit().putStringSet(KEY_TRACKED_TASK_IDS, updated).apply()
    }

    private fun untrackTaskId(taskId: Int) {
        val updated = getTrackedTaskIds().map { it.toString() }.toMutableSet()
        updated.remove(taskId.toString())
        registryPrefs().edit().putStringSet(KEY_TRACKED_TASK_IDS, updated).apply()
    }

    companion object {
        private const val TAG = "FlowraaNotifScheduler"
        private const val NOTIFICATION_ACCENT_COLOR = 0xFF4F46E5.toInt()
        private const val ALARM_REGISTRY_PREFS = "flowra_alarm_registry"
        private const val KEY_TRACKED_TASK_IDS = "tracked_task_ids"

        const val ACTION_FIRE_TASK_REMINDER = "com.flowra.flowra.ACTION_FIRE_TASK_REMINDER"
        const val ACTION_FIRE_PRE_ALERT = "com.flowra.flowra.ACTION_FIRE_PRE_ALERT"
        const val ACTION_FIRE_SNOOZED = "com.flowra.flowra.ACTION_FIRE_SNOOZED"

        const val KIND_TASK_REMINDER = "task_reminder"
        const val KIND_PRE_ALERT = "pre_alert"
        const val KIND_SNOOZED = "snoozed"

        const val EXTRA_ALARM_KIND = "alarm_kind"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_TASK_TITLE = "task_title"
        const val EXTRA_START_TIME = "start_time"
        const val EXTRA_END_TIME = "end_time"
        const val EXTRA_DURATION_MINUTES = "duration_minutes"
        const val EXTRA_PRIORITY = "priority"
        const val EXTRA_NOTIFICATION_TYPE = "notification_type"
        const val EXTRA_ENABLE_STUDY_LOCK = "enable_study_lock"
        const val EXTRA_PRE_ALERT_MINUTES = "pre_alert_minutes"

        val REMINDER_VIBRATION_PATTERN = longArrayOf(0L, 500L, 200L, 500L)
        val ALARM_VIBRATION_PATTERN = longArrayOf(0L, 1000L, 500L, 1000L, 500L, 1000L)

        private const val ACTION_OFFSET_START = 300_000
        private const val ACTION_OFFSET_SNOOZE = 400_000
        private const val ACTION_OFFSET_DONE = 500_000
        private const val ACTION_OFFSET_ACCEPT_LOCK = 600_000
        private const val ACTION_OFFSET_REJECT_LOCK = 700_000
        private const val ACTION_OFFSET_CONTENT = 800_000

        fun createNotificationChannels(nm: NotificationManager) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

            val reminderSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val alarmAudioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val reminderChannel = NotificationChannel(
                AppConstants.STUDY_ALERT_CHANNEL_ID,
                AppConstants.STUDY_ALERT_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = AppConstants.STUDY_ALERT_CHANNEL_DESC
                enableVibration(true)
                vibrationPattern = REMINDER_VIBRATION_PATTERN
                enableLights(true)
                setShowBadge(true)
                setSound(reminderSound, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build())
            }

            val alarmChannel = NotificationChannel(
                AppConstants.ALARM_ALERT_CHANNEL_ID,
                AppConstants.ALARM_ALERT_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = AppConstants.ALARM_ALERT_CHANNEL_DESC
                enableVibration(true)
                vibrationPattern = ALARM_VIBRATION_PATTERN
                enableLights(true)
                setShowBadge(true)
                setSound(alarmSound, alarmAudioAttrs)
            }

            val studyLockPromptChannel = NotificationChannel(
                AppConstants.STUDY_LOCK_PROMPT_CHANNEL_ID,
                AppConstants.STUDY_LOCK_PROMPT_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = AppConstants.STUDY_LOCK_PROMPT_CHANNEL_DESC
                enableVibration(true)
                vibrationPattern = ALARM_VIBRATION_PATTERN
                enableLights(true)
                setShowBadge(true)
                setSound(alarmSound, alarmAudioAttrs)
            }

            val studyLockActiveChannel = NotificationChannel(
                AppConstants.STUDY_LOCK_ACTIVE_CHANNEL_ID,
                AppConstants.STUDY_LOCK_ACTIVE_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = AppConstants.STUDY_LOCK_ACTIVE_CHANNEL_DESC
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }

            nm.createNotificationChannel(reminderChannel)
            nm.createNotificationChannel(alarmChannel)
            nm.createNotificationChannel(studyLockPromptChannel)
            nm.createNotificationChannel(studyLockActiveChannel)
        }

        fun computeScheduledEpochMillis(
            dateStr: String,
            timeStr: String,
            zoneId: ZoneId = ZoneId.systemDefault(),
        ): Long? = runCatching {
            val dateParts = dateStr.split("-")
            val timeParts = timeStr.split(":")
            if (dateParts.size < 3 || timeParts.size < 2) return null

            val date = LocalDate.of(
                dateParts[0].toInt(),
                dateParts[1].toInt(),
                dateParts[2].toInt(),
            )
            val time = LocalTime.of(
                timeParts[0].toInt(),
                timeParts[1].toInt(),
            )
            LocalDateTime.of(date, time).atZone(zoneId).toInstant().toEpochMilli()
        }.getOrNull()

        fun buildAlarmIntent(
            context: Context,
            action: String,
            spec: AlarmNotificationSpec,
        ): Intent = Intent(context, TaskAlarmReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_ALARM_KIND, spec.kind)
            putExtra(EXTRA_TASK_ID, spec.taskId)
            putExtra(EXTRA_TASK_TITLE, spec.title)
            putExtra(EXTRA_START_TIME, spec.startTime)
            putExtra(EXTRA_END_TIME, spec.endTime)
            putExtra(EXTRA_DURATION_MINUTES, spec.durationMinutes)
            putExtra(EXTRA_PRIORITY, spec.priority)
            putExtra(EXTRA_NOTIFICATION_TYPE, spec.notificationType)
            putExtra(EXTRA_ENABLE_STUDY_LOCK, spec.enableStudyLock)
            putExtra(EXTRA_PRE_ALERT_MINUTES, spec.preAlertMinutes)
        }

        fun buildNotificationForSpec(
            context: Context,
            spec: AlarmNotificationSpec,
        ): Pair<Int, Notification> {
            val taskId = spec.taskId
            return when (spec.kind) {
                KIND_PRE_ALERT -> {
                    val notifId = taskId + AppConstants.PRE_ALERT_NOTIFICATION_OFFSET
                    val body = "${spec.title} starts in ${spec.preAlertMinutes} minutes"
                    val contentPi = createLaunchPendingIntent(
                        context = context,
                        requestCode = notifId + ACTION_OFFSET_CONTENT,
                        payload = "prealert:$taskId",
                    )
                    val notification = NotificationCompat.Builder(context, AppConstants.STUDY_ALERT_CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(NOTIFICATION_ACCENT_COLOR)
                        .setContentTitle("⏰ Coming Up")
                        .setContentText(body)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setVibrate(REMINDER_VIBRATION_PATTERN)
                        .setAutoCancel(true)
                        .setContentIntent(contentPi)
                        .build()
                    notifId to notification
                }

                KIND_SNOOZED -> {
                    val body = "${spec.title}\nTime to study!"
                    val contentPi = createLaunchPendingIntent(
                        context = context,
                        requestCode = taskId + ACTION_OFFSET_CONTENT,
                        payload = "task:$taskId",
                    )
                    val builder = NotificationCompat.Builder(context, AppConstants.STUDY_ALERT_CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_notification)
                        .setColor(NOTIFICATION_ACCENT_COLOR)
                        .setContentTitle("📚 Snoozed Reminder")
                        .setContentText(body)
                        .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                        .setPriority(NotificationCompat.PRIORITY_MAX)
                        .setCategory(NotificationCompat.CATEGORY_REMINDER)
                        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                        .setVibrate(REMINDER_VIBRATION_PATTERN)
                        .setAutoCancel(false)
                        .setContentIntent(contentPi)
                    addStandardTaskActions(context, builder, taskId)
                    taskId to builder.build()
                }

                else -> {
                    if (spec.enableStudyLock) {
                        val title = "🔒 Study Lock Ready"
                        val body =
                            "${spec.title}\nStarts now (${spec.startTime} – ${spec.endTime}). Tap Accept to start distraction blocking for ${spec.durationMinutes}m."
                        val contentPi = createLaunchPendingIntent(
                            context = context,
                            requestCode = taskId + ACTION_OFFSET_CONTENT,
                            payload = "studylock:$taskId",
                        )
                        val acceptIntent = Intent(context, StudyLockActionReceiver::class.java).apply {
                            action = StudyLockActionReceiver.ACTION_ACCEPT_LOCK
                            putExtra(StudyLockActionReceiver.EXTRA_TASK_ID, taskId)
                            putExtra(StudyLockActionReceiver.EXTRA_TASK_TITLE, spec.title)
                            putExtra(StudyLockActionReceiver.EXTRA_DURATION_MINUTES, spec.durationMinutes)
                            putExtra(StudyLockActionReceiver.EXTRA_NOTIFICATION_ID, taskId)
                        }
                        val rejectIntent = Intent(context, StudyLockActionReceiver::class.java).apply {
                            action = StudyLockActionReceiver.ACTION_REJECT_LOCK
                            putExtra(StudyLockActionReceiver.EXTRA_TASK_ID, taskId)
                            putExtra(StudyLockActionReceiver.EXTRA_TASK_TITLE, spec.title)
                            putExtra(StudyLockActionReceiver.EXTRA_DURATION_MINUTES, spec.durationMinutes)
                            putExtra(StudyLockActionReceiver.EXTRA_NOTIFICATION_ID, taskId)
                        }
                        val acceptPi = PendingIntent.getBroadcast(
                            context,
                            taskId + ACTION_OFFSET_ACCEPT_LOCK,
                            acceptIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        )
                        val rejectPi = PendingIntent.getBroadcast(
                            context,
                            taskId + ACTION_OFFSET_REJECT_LOCK,
                            rejectIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                        )
                        val notification = NotificationCompat.Builder(
                            context,
                            AppConstants.STUDY_LOCK_PROMPT_CHANNEL_ID,
                        )
                            .setSmallIcon(R.drawable.ic_notification)
                            .setColor(NOTIFICATION_ACCENT_COLOR)
                            .setContentTitle(title)
                            .setContentText(body)
                            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                            .setPriority(NotificationCompat.PRIORITY_MAX)
                            .setCategory(NotificationCompat.CATEGORY_ALARM)
                            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                            .setVibrate(ALARM_VIBRATION_PATTERN)
                            .setFullScreenIntent(contentPi, true)
                            .setAutoCancel(false)
                            .setContentIntent(contentPi)
                            .addAction(0, "🔒 Accept & Start Study Lock", acceptPi)
                            .addAction(0, "✕ Reject / Skip Lock", rejectPi)
                            .build()
                        taskId to notification
                    } else {
                        val isAlarmStyle = spec.notificationType == "Alarm-style reminder"
                        val isSilent = spec.notificationType == "Silent popup"
                        val isCritical = spec.priority == "Critical"
                        val title = "📚 Study Time"
                        val body = "${spec.title}\n${spec.startTime} – ${spec.endTime}"
                        val contentPi = createLaunchPendingIntent(
                            context = context,
                            requestCode = taskId + ACTION_OFFSET_CONTENT,
                            payload = "task:$taskId",
                        )

                        if (isSilent) {
                            val notification = NotificationCompat.Builder(
                                context,
                                AppConstants.STUDY_ALERT_CHANNEL_ID,
                            )
                                .setSmallIcon(R.drawable.ic_notification)
                                .setColor(NOTIFICATION_ACCENT_COLOR)
                                .setContentTitle(title)
                                .setContentText(body)
                                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                                .setPriority(NotificationCompat.PRIORITY_LOW)
                                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                                .setSilent(true)
                                .setAutoCancel(true)
                                .setContentIntent(contentPi)
                                .build()
                            return taskId to notification
                        }

                        val channelId = if (isAlarmStyle) {
                            AppConstants.ALARM_ALERT_CHANNEL_ID
                        } else {
                            AppConstants.STUDY_ALERT_CHANNEL_ID
                        }
                        val useFullScreen = isAlarmStyle || isCritical
                        val builder = NotificationCompat.Builder(context, channelId)
                            .setSmallIcon(R.drawable.ic_notification)
                            .setColor(NOTIFICATION_ACCENT_COLOR)
                            .setContentTitle(title)
                            .setContentText(body)
                            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                            .setPriority(NotificationCompat.PRIORITY_MAX)
                            .setCategory(
                                if (isAlarmStyle || isCritical) {
                                    NotificationCompat.CATEGORY_ALARM
                                } else {
                                    NotificationCompat.CATEGORY_REMINDER
                                },
                            )
                            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                            .setVibrate(
                                if (isAlarmStyle) ALARM_VIBRATION_PATTERN else REMINDER_VIBRATION_PATTERN,
                            )
                            .setAutoCancel(false)
                            .setContentIntent(contentPi)
                        if (useFullScreen) {
                            builder.setFullScreenIntent(contentPi, true)
                        }
                        addStandardTaskActions(context, builder, taskId)
                        taskId to builder.build()
                    }
                }
            }
        }

        private fun addStandardTaskActions(
            context: Context,
            builder: NotificationCompat.Builder,
            taskId: Int,
        ) {
            val startPi = createTaskActionPendingIntent(
                context = context,
                requestCode = taskId + ACTION_OFFSET_START,
                action = NotificationActionReceiver.ACTION_START_NOW,
                taskId = taskId,
            )
            val snoozePi = createTaskActionPendingIntent(
                context = context,
                requestCode = taskId + ACTION_OFFSET_SNOOZE,
                action = NotificationActionReceiver.ACTION_SNOOZE_10,
                taskId = taskId,
            )
            val donePi = createTaskActionPendingIntent(
                context = context,
                requestCode = taskId + ACTION_OFFSET_DONE,
                action = NotificationActionReceiver.ACTION_DONE,
                taskId = taskId,
            )
            builder
                .addAction(0, "▶ Start Now", startPi)
                .addAction(0, "⏰ Snooze 10m", snoozePi)
                .addAction(0, "✓ Done", donePi)
        }

        private fun createTaskActionPendingIntent(
            context: Context,
            requestCode: Int,
            action: String,
            taskId: Int,
        ): PendingIntent {
            val intent = Intent(context, NotificationActionReceiver::class.java).apply {
                this.action = action
                putExtra(NotificationActionReceiver.EXTRA_TASK_ID, taskId)
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun createLaunchPendingIntent(
            context: Context,
            requestCode: Int,
            payload: String,
        ): PendingIntent {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_NOTIFICATION_PAYLOAD, payload)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        fun postNotificationSafely(
            context: Context,
            notificationId: Int,
            notification: Notification,
        ) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                !NotificationManagerCompat.from(context).areNotificationsEnabled()
            ) {
                return
            }
            try {
                nm.notify(notificationId, notification)
            } catch (se: SecurityException) {
                Log.w(TAG, "Missing notification permission: ${se.message}")
            }
        }
    }
}
