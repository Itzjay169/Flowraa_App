package com.flowra.flowra

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telecom.TelecomManager
import android.util.Log
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.di.FlowraaEntryPoint
import com.flowra.flowra.domain.model.StudyLockLiveState
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Singleton state manager for Study Lock distraction blocking.
 * Keeps track of the active lock session, blocked package list,
 * remaining time, and blocked application attempts.
 */
object StudyLockManager {
    private const val TAG = "StudyLockManager"
    private const val PREFS_NAME = AppConstants.STUDY_LOCK_PREFS_NAME
    private const val KEY_IS_ACTIVE = "key_is_active"
    private const val KEY_TASK_ID = "key_task_id"
    private const val KEY_TASK_TITLE = "key_task_title"
    private const val KEY_START_TIME = "key_start_time"
    private const val KEY_END_TIME = "key_end_time"
    private const val KEY_DURATION_MINUTES = "key_duration_minutes"
    private const val KEY_BLOCKED_PACKAGES = "key_blocked_packages"
    private const val KEY_BLOCKED_ATTEMPTS = "key_blocked_attempts"

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    var isLockActive: Boolean = false
        private set

    var currentTaskId: Int? = null
        private set

    var currentTaskTitle: String = "Study Session"
        private set

    var durationMinutes: Int = 25
        private set

    var startTimeMillis: Long = 0L
        private set

    var endTimeMillis: Long = 0L
        private set

    var blockedAttemptsCount: Int = 0
        private set

    var isPausedDueToPermission: Boolean = false

    private val blockedPackages: MutableSet<String> =
        java.util.Collections.synchronizedSet(mutableSetOf())
    @Volatile
    private var lastAttemptPackage: String? = null
    @Volatile
    private var lastAttemptTimestamp: Long = 0L

    private val _liveState = MutableStateFlow(StudyLockLiveState())
    val liveState: StateFlow<StudyLockLiveState> = _liveState.asStateFlow()

    var onSessionStateChanged: ((StudyLockLiveState) -> Unit)? = null
    var onBlockedAttemptDetected: ((String, String, Long) -> Unit)? = null

    val defaultBlockedList: List<String> =
        AppConstants.defaultBlockedApps.map { it.packageName }

    // Never blocked, even if listed: system screens (the user must always be able to
    // turn Flowraa off or uninstall it), phone calls and UPI payment apps.
    private val neverBlocked: MutableSet<String> = java.util.Collections.synchronizedSet(
        mutableSetOf(
            "com.android.settings",
            "com.android.systemui",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.google.android.apps.nbu.paisa.user", // Google Pay
            "com.phonepe.app",
            "net.one97.paytm",
            "in.org.npci.upiapp", // BHIM
        ),
    )

    fun isNeverBlocked(packageName: String): Boolean = packageName in neverBlocked

    fun initialize(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        isLockActive = prefs.getBoolean(KEY_IS_ACTIVE, false)
        currentTaskId = if (prefs.contains(KEY_TASK_ID)) prefs.getInt(KEY_TASK_ID, -1).takeIf { it != -1 } else null
        currentTaskTitle = prefs.getString(KEY_TASK_TITLE, "Study Session") ?: "Study Session"
        durationMinutes = prefs.getInt(KEY_DURATION_MINUTES, 25)
        startTimeMillis = prefs.getLong(KEY_START_TIME, 0L)
        endTimeMillis = prefs.getLong(KEY_END_TIME, 0L)
        blockedAttemptsCount = prefs.getInt(KEY_BLOCKED_ATTEMPTS, 0)

        val savedPackages = prefs.getStringSet(KEY_BLOCKED_PACKAGES, null)
        blockedPackages.clear()
        // null = never saved; an empty set means the user switched every app off.
        blockedPackages.addAll(savedPackages ?: defaultBlockedList)

        runCatching {
            (context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager)?.defaultDialerPackage
        }.getOrNull()?.let { neverBlocked.add(it) }

        if (isLockActive && System.currentTimeMillis() >= endTimeMillis) {
            Log.d(TAG, "Restored session has already expired. Stopping.")
            stopLock(context, endedEarly = false, completed = true)
        } else {
            emitStateChanged()
        }
    }

    fun startLock(
        context: Context,
        taskId: Int?,
        taskTitle: String,
        durationMin: Int,
        packagesToBlock: List<String>? = null,
    ) {
        isLockActive = true
        isPausedDueToPermission = false
        currentTaskId = taskId
        currentTaskTitle = taskTitle.ifBlank { "Study Session" }
        durationMinutes = if (durationMin > 0) durationMin else 25
        startTimeMillis = System.currentTimeMillis()
        endTimeMillis = startTimeMillis + (durationMinutes * 60 * 1000L)
        blockedAttemptsCount = 0

        if (packagesToBlock != null) {
            blockedPackages.clear()
            blockedPackages.addAll(packagesToBlock)
        }

        saveState(context)

        val serviceIntent = Intent(context, StudyLockService::class.java).apply {
            action = StudyLockService.ACTION_START_LOCK
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(serviceIntent)
            } else {
                context.startService(serviceIntent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error starting StudyLockService: ${e.message}")
        }

        emitStateChanged()
    }

    fun stopLock(
        context: Context,
        endedEarly: Boolean = false,
        completed: Boolean = false,
        persistInManager: Boolean = true,
    ) {
        if (!isLockActive) return

        val elapsedSec = getElapsedTimeSeconds()
        val finalAttempts = blockedAttemptsCount
        val capturedTaskId = currentTaskId

        isLockActive = false
        isPausedDueToPermission = false

        val serviceIntent = Intent(context, StudyLockService::class.java).apply {
            action = StudyLockService.ACTION_STOP_LOCK
        }
        try {
            context.stopService(serviceIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping service: ${e.message}")
        }

        clearState(context)
        emitStateChanged()

        if (persistInManager) {
            val statusStr = when {
                completed -> AppConstants.LOCK_STATUS_COMPLETED
                endedEarly -> AppConstants.LOCK_STATUS_ENDED_EARLY
                else -> AppConstants.LOCK_STATUS_ENDED_EARLY
            }
            persistSessionFinalization(context.applicationContext, statusStr, elapsedSec, finalAttempts)
        }

        val broadcast = Intent("${context.packageName}.STUDY_LOCK_STATE_CHANGED").apply {
            putExtra("status", if (completed) "completed" else if (endedEarly) "ended_early" else "stopped")
            putExtra("task_id", capturedTaskId ?: -1)
            putExtra("duration_minutes", durationMinutes)
            putExtra("elapsed_seconds", elapsedSec)
            putExtra("blocked_attempts", finalAttempts)
            setPackage(context.packageName)
        }
        context.sendBroadcast(broadcast)
    }

    fun isPackageBlocked(packageName: String): Boolean {
        if (!isLockActive || isPausedDueToPermission) return false
        return packageName !in neverBlocked && packageName in blockedPackages
    }

    fun recordBlockedAttempt(context: Context, packageName: String) {
        val now = System.currentTimeMillis()
        if (packageName == lastAttemptPackage && (now - lastAttemptTimestamp) < 1500) {
            return
        }

        lastAttemptPackage = packageName
        lastAttemptTimestamp = now
        blockedAttemptsCount++

        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_BLOCKED_ATTEMPTS, blockedAttemptsCount).apply()

        val appLabel = try {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            packageName
        }

        persistBlockedAttempt(context.applicationContext, packageName, appLabel, now)

        Handler(Looper.getMainLooper()).post {
            onBlockedAttemptDetected?.invoke(packageName, appLabel, now)
        }

        emitStateChanged()
    }

    fun updateBlockedPackages(context: Context, packages: List<String>) {
        val snapshot = packages.toSet()
        synchronized(blockedPackages) {
            blockedPackages.clear()
            blockedPackages.addAll(snapshot)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putStringSet(KEY_BLOCKED_PACKAGES, snapshot).apply()
        emitStateChanged()
    }

    fun getBlockedPackages(): List<String> = synchronized(blockedPackages) { blockedPackages.toList() }

    fun getRemainingSeconds(): Long {
        if (!isLockActive) return 0L
        val remaining = (endTimeMillis - System.currentTimeMillis()) / 1000L
        return if (remaining > 0) remaining else 0L
    }

    fun getElapsedTimeSeconds(): Long {
        if (startTimeMillis == 0L) return 0L
        // Capped at the planned end: a session found expired hours later must not count those hours.
        val now = System.currentTimeMillis()
        val until = if (endTimeMillis > 0L) minOf(now, endTimeMillis) else now
        val elapsed = (until - startTimeMillis) / 1000L
        return if (elapsed > 0) elapsed else 0L
    }

    fun getLiveStateSnapshot(): StudyLockLiveState = StudyLockLiveState(
        isActive = isLockActive,
        isPaused = isPausedDueToPermission,
        taskId = currentTaskId,
        taskTitle = currentTaskTitle,
        durationMinutes = durationMinutes,
        remainingSeconds = getRemainingSeconds(),
        elapsedSeconds = getElapsedTimeSeconds(),
        blockedAttempts = blockedAttemptsCount,
        blockedPackages = getBlockedPackages(),
    )

    private fun saveState(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pkgSnapshot = synchronized(blockedPackages) { blockedPackages.toSet() }
        prefs.edit()
            .putBoolean(KEY_IS_ACTIVE, isLockActive)
            .putInt(KEY_TASK_ID, currentTaskId ?: -1)
            .putString(KEY_TASK_TITLE, currentTaskTitle)
            .putInt(KEY_DURATION_MINUTES, durationMinutes)
            .putLong(KEY_START_TIME, startTimeMillis)
            .putLong(KEY_END_TIME, endTimeMillis)
            .putInt(KEY_BLOCKED_ATTEMPTS, blockedAttemptsCount)
            .putStringSet(KEY_BLOCKED_PACKAGES, pkgSnapshot)
            .apply()
    }

    private fun clearState(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_IS_ACTIVE, false)
            .putInt(KEY_BLOCKED_ATTEMPTS, 0)
            .apply()
    }

    private fun emitStateChanged() {
        val snapshot = getLiveStateSnapshot()
        _liveState.value = snapshot
        Handler(Looper.getMainLooper()).post {
            onSessionStateChanged?.invoke(snapshot)
        }
    }

    private fun persistBlockedAttempt(
        appContext: Context,
        packageName: String,
        appLabel: String,
        timestampMillis: Long,
    ) {
        ioScope.launch {
            runCatching {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    FlowraaEntryPoint::class.java,
                )
                entryPoint.studyLockRepository().recordBlockedAttemptInDb(
                    packageName = packageName,
                    appName = appLabel,
                    timestampMillis = timestampMillis,
                )
            }
        }
    }

    private fun persistSessionFinalization(
        appContext: Context,
        status: String,
        elapsedSeconds: Long,
        blockedAttempts: Int,
    ) {
        ioScope.launch {
            runCatching {
                val entryPoint = EntryPointAccessors.fromApplication(
                    appContext,
                    FlowraaEntryPoint::class.java,
                )
                val repo = entryPoint.studyLockRepository()
                repo.finalizeLatestActiveSession(status, elapsedSeconds, blockedAttempts)
                repo.loadSessionHistory()
            }
        }
    }
}
