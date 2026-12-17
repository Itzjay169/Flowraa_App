package com.flowra.flowra

import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Build
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.platform.notification.AlarmNotificationSpec
import com.flowra.flowra.platform.notification.AndroidTaskNotificationScheduler
import com.flowra.flowra.platform.notification.RescheduleAlarmsReceiver
import com.flowra.flowra.ui.navigation.FlowraaRoutes
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class NotificationSchedulerTest {

    private lateinit var context: Context
    private lateinit var notificationManager: NotificationManager
    private lateinit var alarmManager: AlarmManager
    private lateinit var scheduler: AndroidTaskNotificationScheduler

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        scheduler = AndroidTaskNotificationScheduler(context)
    }

    @Test
    fun createsAllFourNotificationChannelsWithExpectedSettings() {
        scheduler.ensureChannelsCreated()

        val reminder = notificationManager.getNotificationChannel(AppConstants.STUDY_ALERT_CHANNEL_ID)
        assertNotNull(reminder)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, reminder.importance)
        assertArrayEquals(
            AndroidTaskNotificationScheduler.REMINDER_VIBRATION_PATTERN,
            reminder.vibrationPattern,
        )

        val alarm = notificationManager.getNotificationChannel(AppConstants.ALARM_ALERT_CHANNEL_ID)
        assertNotNull(alarm)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, alarm.importance)
        assertEquals(AudioAttributes.USAGE_ALARM, alarm.audioAttributes?.usage)
        assertArrayEquals(
            AndroidTaskNotificationScheduler.ALARM_VIBRATION_PATTERN,
            alarm.vibrationPattern,
        )

        val prompt = notificationManager.getNotificationChannel(AppConstants.STUDY_LOCK_PROMPT_CHANNEL_ID)
        assertNotNull(prompt)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, prompt.importance)
        assertEquals(AudioAttributes.USAGE_ALARM, prompt.audioAttributes?.usage)

        val active = notificationManager.getNotificationChannel(AppConstants.STUDY_LOCK_ACTIVE_CHANNEL_ID)
        assertNotNull(active)
        assertEquals(NotificationManager.IMPORTANCE_LOW, active.importance)
        assertNull(active.sound)
    }

    @Test
    fun buildsDistinctNotificationsForStandardAlarmSilentPreAlertAndStudyLock() {
        val standardSpec = AlarmNotificationSpec(
            taskId = 10,
            title = "Math Review",
            startTime = "14:00",
            endTime = "15:00",
            durationMinutes = 60,
            priority = "Normal",
            notificationType = "Sound + vibration",
        )
        val (stdId, stdNotif) = AndroidTaskNotificationScheduler.buildNotificationForSpec(context, standardSpec)
        assertEquals(10, stdId)
        assertEquals(AppConstants.STUDY_ALERT_CHANNEL_ID, stdNotif.channelId)
        assertEquals(3, stdNotif.actions.size)
        assertEquals("▶ Start Now", stdNotif.actions[0].title.toString())
        assertEquals("⏰ Snooze 10m", stdNotif.actions[1].title.toString())
        assertEquals("✓ Done", stdNotif.actions[2].title.toString())
        assertNull(stdNotif.fullScreenIntent)

        val alarmSpec = standardSpec.copy(
            taskId = 11,
            priority = "Critical",
            notificationType = "Alarm-style reminder",
        )
        val (_, alarmNotif) = AndroidTaskNotificationScheduler.buildNotificationForSpec(context, alarmSpec)
        assertEquals(AppConstants.ALARM_ALERT_CHANNEL_ID, alarmNotif.channelId)
        assertEquals(Notification.CATEGORY_ALARM, alarmNotif.category)
        assertNotNull(alarmNotif.fullScreenIntent)
        assertEquals(3, alarmNotif.actions.size)

        val silentSpec = standardSpec.copy(
            taskId = 12,
            notificationType = "Silent popup",
        )
        val (_, silentNotif) = AndroidTaskNotificationScheduler.buildNotificationForSpec(context, silentSpec)
        assertNull(silentNotif.actions)

        val lockSpec = standardSpec.copy(
            taskId = 13,
            enableStudyLock = true,
        )
        val (_, lockNotif) = AndroidTaskNotificationScheduler.buildNotificationForSpec(context, lockSpec)
        assertEquals(AppConstants.STUDY_LOCK_PROMPT_CHANNEL_ID, lockNotif.channelId)
        assertNotNull(lockNotif.fullScreenIntent)
        assertEquals(2, lockNotif.actions.size)
        assertEquals("🔒 Accept & Start Study Lock", lockNotif.actions[0].title.toString())
        assertEquals("✕ Reject / Skip Lock", lockNotif.actions[1].title.toString())

        val preAlertSpec = standardSpec.copy(
            taskId = 14,
            kind = AndroidTaskNotificationScheduler.KIND_PRE_ALERT,
            preAlertMinutes = 15,
        )
        val (preId, preNotif) = AndroidTaskNotificationScheduler.buildNotificationForSpec(context, preAlertSpec)
        assertEquals(14 + AppConstants.PRE_ALERT_NOTIFICATION_OFFSET, preId)
        assertEquals(
            "Math Review starts in 15 minutes",
            preNotif.extras.getString(Notification.EXTRA_TEXT),
        )

        val snoozedSpec = standardSpec.copy(
            taskId = 15,
            kind = AndroidTaskNotificationScheduler.KIND_SNOOZED,
        )
        val (snzId, snzNotif) = AndroidTaskNotificationScheduler.buildNotificationForSpec(context, snoozedSpec)
        assertEquals(15, snzId)
        assertEquals("📚 Snoozed Reminder", snzNotif.extras.getString(Notification.EXTRA_TITLE))
    }

    @Test
    fun schedulesPreAlertSnoozeAndCancelsTaskAlarms() {
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        }

        val futureDt = LocalDateTime.now().plusHours(2)
        val task = Task(
            id = 42,
            title = "Physics Lab",
            subject = "Study",
            date = "%04d-%02d-%02d".format(futureDt.year, futureDt.monthValue, futureDt.dayOfMonth),
            startTime = "%02d:%02d".format(futureDt.hour, futureDt.minute),
            endTime = "%02d:%02d".format(futureDt.plusHours(1).hour, futureDt.plusHours(1).minute),
            createdAt = futureDt.toString(),
            updatedAt = futureDt.toString(),
        )

        scheduler.scheduleTaskNotification(task)
        scheduler.schedulePreAlert(task, 10)
        assertEquals(2, shadowAlarmManager.scheduledAlarms.size)

        scheduler.snoozeNotification(task, 10)
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)

        scheduler.cancelTaskNotification(42)
        assertTrue(shadowAlarmManager.scheduledAlarms.isEmpty())
    }

    @Test
    fun postsBudgetWarningAt80PercentAndExceededAt100Percent() {
        val shadowNm = Shadows.shadowOf(notificationManager)
        scheduler.showBudgetWarning("Food", 850.0, 1000.0, "₹")
        scheduler.showBudgetWarning("Travel", 1200.0, 1000.0, "₹")

        val titles = shadowNm.allNotifications.map { it.extras.getString(Notification.EXTRA_TITLE) }
        assertTrue(titles.contains("⚠️ Budget Warning"))
        assertTrue(titles.contains("🚨 Budget Exceeded!"))
    }

    @Test
    fun parsesDeepLinksAndListsAllRescheduleBroadcastActions() {
        assertEquals(
            FlowraaRoutes.focusRoute(7),
            MainActivity.parseDeepLinkRoute(
                Intent().putExtra(MainActivity.EXTRA_NOTIFICATION_PAYLOAD, "task:7"),
            ),
        )
        assertEquals(
            FlowraaRoutes.focusRoute(9),
            MainActivity.parseDeepLinkRoute(
                Intent().putExtra(MainActivity.EXTRA_NOTIFICATION_PAYLOAD, "prealert:9"),
            ),
        )
        assertEquals(
            FlowraaRoutes.STUDY_LOCK,
            MainActivity.parseDeepLinkRoute(
                Intent().putExtra(MainActivity.EXTRA_NOTIFICATION_PAYLOAD, "studylock:11"),
            ),
        )

        assertTrue(RescheduleAlarmsReceiver.SUPPORTED_ACTIONS.contains(Intent.ACTION_BOOT_COMPLETED))
        assertTrue(RescheduleAlarmsReceiver.SUPPORTED_ACTIONS.contains(Intent.ACTION_MY_PACKAGE_REPLACED))
        assertTrue(RescheduleAlarmsReceiver.SUPPORTED_ACTIONS.contains(Intent.ACTION_TIMEZONE_CHANGED))
        assertTrue(RescheduleAlarmsReceiver.SUPPORTED_ACTIONS.contains(Intent.ACTION_TIME_CHANGED))
        assertTrue(RescheduleAlarmsReceiver.SUPPORTED_ACTIONS.contains(Intent.ACTION_LOCALE_CHANGED))
    }
}
