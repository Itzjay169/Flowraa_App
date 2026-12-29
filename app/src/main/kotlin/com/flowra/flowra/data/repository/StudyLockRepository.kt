package com.flowra.flowra.data.repository

import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import com.flowra.flowra.StudyLockManager
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.data.local.FlowraaDatabase
import com.flowra.flowra.data.local.dao.BlockedAppDao
import com.flowra.flowra.data.local.dao.StudyLockAttemptDao
import com.flowra.flowra.data.local.dao.StudyLockSessionDao
import com.flowra.flowra.data.local.entity.BlockedAppEntity
import com.flowra.flowra.data.local.entity.StudyLockAttemptEntity
import com.flowra.flowra.data.local.entity.StudyLockSessionEntity
import com.flowra.flowra.domain.model.BlockedApp
import com.flowra.flowra.domain.model.InstalledAppInfo
import com.flowra.flowra.domain.model.PermissionStatus
import com.flowra.flowra.domain.model.StudyLockAttempt
import com.flowra.flowra.domain.model.StudyLockLiveState
import com.flowra.flowra.domain.model.StudyLockSession
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StudyLockRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val blockedAppDao: BlockedAppDao,
    private val sessionDao: StudyLockSessionDao,
    private val attemptDao: StudyLockAttemptDao,
) {
    private val _blockedApps = MutableStateFlow<List<BlockedApp>>(emptyList())
    val blockedApps: StateFlow<List<BlockedApp>> = _blockedApps.asStateFlow()

    private val _sessionHistory = MutableStateFlow<List<StudyLockSession>>(emptyList())
    val sessionHistory: StateFlow<List<StudyLockSession>> = _sessionHistory.asStateFlow()

    private val _permissions = MutableStateFlow(readPermissionStatus())
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    val liveState: StateFlow<StudyLockLiveState> = StudyLockManager.liveState

    suspend fun loadBlockedApps(): List<BlockedApp> {
        val apps = blockedAppDao.getAll().map { it.toDomain() }
        _blockedApps.value = apps
        syncBlockedPackagesToManager(apps)
        return apps
    }

    suspend fun toggleAppBlocked(id: Int, isBlocked: Boolean) {
        blockedAppDao.toggleBlocked(id, if (isBlocked) 1 else 0)
        loadBlockedApps()
    }

    suspend fun addBlockedApp(
        packageName: String,
        appName: String,
        category: String? = null,
    ) {
        val now = LocalDateTime.now().toString()
        blockedAppDao.insertOrReplace(
            BlockedAppEntity(
                packageName = packageName,
                appName = appName,
                isBlocked = 1,
                category = category,
                createdAt = now,
            ),
        )
        loadBlockedApps()
    }

    suspend fun removeBlockedApp(id: Int) {
        blockedAppDao.deleteById(id)
        loadBlockedApps()
    }

    suspend fun resetDefaultBlockedApps() {
        val now = LocalDateTime.now().toString()
        blockedAppDao.deleteAll()
        AppConstants.defaultBlockedApps.forEach { spec ->
            blockedAppDao.insertIgnore(
                BlockedAppEntity(
                    packageName = spec.packageName,
                    appName = spec.appName,
                    isBlocked = 1,
                    category = spec.category,
                    createdAt = now,
                ),
            )
        }
        loadBlockedApps()
    }

    suspend fun loadSessionHistory(limit: Int = 50): List<StudyLockSession> {
        val sessions = sessionDao.getRecent(limit).map { it.toDomain() }
        _sessionHistory.value = sessions
        return sessions
    }

    suspend fun getAttemptsForSession(sessionId: Int): List<StudyLockAttempt> =
        attemptDao.getBySessionId(sessionId).map { it.toDomain() }

    suspend fun startStudyLock(
        taskId: Int?,
        taskTitle: String,
        durationMinutes: Int,
    ): StudyLockLiveState {
        val activePackages = loadBlockedApps()
            .filter { it.isBlocked }
            .map { it.packageName }

        val now = LocalDateTime.now().toString()
        sessionDao.insert(
            StudyLockSessionEntity(
                taskId = taskId,
                taskTitle = taskTitle,
                startTime = now,
                plannedDurationMinutes = durationMinutes,
                status = AppConstants.LOCK_STATUS_ACTIVE,
                blockedAttemptsCount = 0,
                createdAt = now,
            ),
        )

        StudyLockManager.startLock(
            context = context,
            taskId = taskId,
            taskTitle = taskTitle,
            durationMin = durationMinutes,
            packagesToBlock = activePackages,
        )
        loadSessionHistory()
        return StudyLockManager.liveState.value
    }

    suspend fun stopStudyLock(endedEarly: Boolean = true, completed: Boolean = false) {
        val elapsedSec = StudyLockManager.getElapsedTimeSeconds()
        val blockedAttempts = StudyLockManager.blockedAttemptsCount
        // Skip duplicate async DB write in StudyLockManager so finalization runs once cleanly here.
        StudyLockManager.stopLock(
            context,
            endedEarly = endedEarly,
            completed = completed,
            persistInManager = false,
        )
        finalizeLatestActiveSession(
            status = when {
                completed -> AppConstants.LOCK_STATUS_COMPLETED
                endedEarly -> AppConstants.LOCK_STATUS_ENDED_EARLY
                else -> AppConstants.LOCK_STATUS_ENDED_EARLY
            },
            elapsedSeconds = elapsedSec,
            blockedAttempts = blockedAttempts,
        )
        loadSessionHistory()
    }

    suspend fun recordAcceptedSession(taskId: Int?, taskTitle: String, durationMinutes: Int) {
        val now = LocalDateTime.now().toString()
        sessionDao.insert(
            StudyLockSessionEntity(
                taskId = taskId,
                taskTitle = taskTitle,
                startTime = now,
                plannedDurationMinutes = durationMinutes,
                status = AppConstants.LOCK_STATUS_ACTIVE,
                blockedAttemptsCount = 0,
                createdAt = now,
            ),
        )
        loadSessionHistory()
    }

    suspend fun recordSkippedSession(taskId: Int?, taskTitle: String, durationMinutes: Int) {
        val now = LocalDateTime.now().toString()
        sessionDao.insert(
            StudyLockSessionEntity(
                taskId = taskId,
                taskTitle = taskTitle,
                startTime = now,
                endTime = now,
                plannedDurationMinutes = durationMinutes,
                actualDurationMinutes = 0,
                status = AppConstants.LOCK_STATUS_SKIPPED,
                blockedAttemptsCount = 0,
                createdAt = now,
            ),
        )
        loadSessionHistory()
    }

    suspend fun recordMissedSession(taskId: Int?, taskTitle: String, durationMinutes: Int) {
        val now = LocalDateTime.now().toString()
        sessionDao.insert(
            StudyLockSessionEntity(
                taskId = taskId,
                taskTitle = taskTitle,
                startTime = now,
                endTime = now,
                plannedDurationMinutes = durationMinutes,
                actualDurationMinutes = 0,
                status = AppConstants.LOCK_STATUS_MISSED,
                blockedAttemptsCount = 0,
                createdAt = now,
            ),
        )
        loadSessionHistory()
    }

    suspend fun recordBlockedAttemptInDb(
        packageName: String,
        appName: String,
        timestampMillis: Long,
    ) {
        val activeSession = sessionDao.getLatestActive()
        val isoTime = LocalDateTime.ofInstant(
            Instant.ofEpochMilli(timestampMillis),
            ZoneId.systemDefault(),
        ).toString()

        attemptDao.insert(
            StudyLockAttemptEntity(
                sessionId = activeSession?.id,
                packageName = packageName,
                appName = appName,
                timestamp = isoTime,
            ),
        )
        activeSession?.id?.let { sessionId ->
            sessionDao.incrementBlockedAttempts(sessionId)
        }
    }

    suspend fun finalizeLatestActiveSession(
        status: String,
        elapsedSeconds: Long,
        blockedAttempts: Int,
    ) {
        val activeSession = sessionDao.getLatestActive() ?: return
        val now = LocalDateTime.now().toString()
        val actualMinutes = kotlin.math.round(elapsedSeconds / 60.0).toInt()
        sessionDao.completeSession(
            id = activeSession.id,
            endTime = now,
            actualMinutes = actualMinutes,
            status = status,
            blockedCount = maxOf(activeSession.blockedAttemptsCount, blockedAttempts),
        )
    }

    private fun syncBlockedPackagesToManager(apps: List<BlockedApp>) {
        val activePackages = apps.filter { it.isBlocked }.map { it.packageName }
        StudyLockManager.updateBlockedPackages(context, activePackages)
    }

    private fun readPermissionStatus(): PermissionStatus {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val notification = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            nm?.areNotificationsEnabled() ?: false
        } else {
            true
        }
        val exactAlarm = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager
            am?.canScheduleExactAlarms() ?: false
        } else {
            true
        }
        return PermissionStatus(
            notification = notification,
            exactAlarm = exactAlarm,
            usageAccess = hasUsageStatsPermission(),
            overlay = Settings.canDrawOverlays(context),
            batteryOptimization = isIgnoringBatteryOptimizations(),
        )
    }

    fun checkPermissions(): PermissionStatus {
        val status = readPermissionStatus()
        _permissions.value = status
        return status
    }

    fun isRestrictedSettingsLikely(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    fun openUsageAccessSettings() {
        launchSettingsIntent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
    }

    fun openOverlayPermissionSettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchSafely(intent)
    }

    fun openExactAlarmSettings() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            launchSafely(intent)
        }
    }

    fun openBatteryOptimizationSettings() {
        // The system list needs no permission; Google Play restricts the direct exemption prompt.
        launchSettingsIntent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    }

    fun openAppInfoSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchSafely(intent)
    }

    fun openNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        launchSafely(intent)
    }

    private val iconCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun clearIconCache() {
        iconCache.clear()
    }

    fun getAppIconDataUri(packageName: String): String? {
        iconCache[packageName]?.let { return it }
        val encoded = runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val sizePx = 96
            val bmp = android.graphics.Bitmap.createBitmap(
                sizePx,
                sizePx,
                android.graphics.Bitmap.Config.ARGB_8888,
            )
            val canvas = android.graphics.Canvas(bmp)
            drawable.setBounds(0, 0, sizePx, sizePx)
            drawable.draw(canvas)
            val stream = java.io.ByteArrayOutputStream()
            bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 90, stream)
            bmp.recycle()
            "data:image/png;base64," + android.util.Base64.encodeToString(
                stream.toByteArray(),
                android.util.Base64.NO_WRAP,
            )
        }.getOrNull()
        if (!encoded.isNullOrEmpty()) {
            iconCache[packageName] = encoded
        }
        return encoded
    }

    suspend fun getInstalledLaunchableApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolveInfos = pm.queryIntentActivities(launcherIntent, 0)
        val seenPackages = mutableSetOf<String>()
        val results = mutableListOf<InstalledAppInfo>()

        for (ri in resolveInfos) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || StudyLockManager.isNeverBlocked(pkg) || !seenPackages.add(pkg)) continue

            val appName = ri.loadLabel(pm)?.toString() ?: pkg
            val isSystem = (ri.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            results.add(InstalledAppInfo(packageName = pkg, appName = appName, isSystemApp = isSystem))
        }
        results.sortedBy { it.appName.lowercase() }
    }

    private fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName,
            )
        }
        if (mode == AppOpsManager.MODE_ALLOWED) return true
        return mode == AppOpsManager.MODE_DEFAULT &&
            context.checkCallingOrSelfPermission(android.Manifest.permission.PACKAGE_USAGE_STATS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
    }

    private fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    private fun launchSettingsIntent(action: String) {
        val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        launchSafely(intent)
    }

    private fun launchSafely(intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            try {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
            } catch (_: Exception) {
            }
        }
    }
}
