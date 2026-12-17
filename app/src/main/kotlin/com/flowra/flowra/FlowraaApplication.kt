package com.flowra.flowra

import android.app.Application
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.data.repository.TaskRepository
import com.flowra.flowra.domain.scheduler.TaskNotificationScheduler
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class FlowraaApplication : Application() {

    @Inject
    lateinit var notificationScheduler: TaskNotificationScheduler

    @Inject
    lateinit var taskRepository: TaskRepository

    @Inject
    lateinit var settingsManager: SettingsManager

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        StudyLockManager.initialize(this)
        notificationScheduler.ensureChannelsCreated()

        appScope.launch {
            runCatching {
                val futureTasks = taskRepository.getAllFutureActiveTasks()
                notificationScheduler.rescheduleAllNotifications(
                    futureTasks = futureTasks,
                    preAlertEnabled = settingsManager.preAlertEnabled,
                    preAlertMinutes = settingsManager.preAlertMinutes,
                )
            }
        }
    }
}
