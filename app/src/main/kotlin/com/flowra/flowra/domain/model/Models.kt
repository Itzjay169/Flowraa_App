package com.flowra.flowra.domain.model

import com.flowra.flowra.core.constants.AppConstants
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class Task(
    val id: Int? = null,
    val title: String,
    val subject: String? = null,
    val startTime: String,
    val endTime: String,
    val date: String,
    val repeatType: String = "Once",
    val repeatDays: String? = null,
    val priority: String = "Normal",
    val notificationType: String = "Sound + vibration",
    val notes: String? = null,
    val status: String = AppConstants.STATUS_UPCOMING,
    val createdAt: String,
    val updatedAt: String,
    val enableStudyLock: Boolean = false,
) {
    val startDateTime: LocalDateTime
        get() = parseDateAndTime(date, startTime)

    val endDateTime: LocalDateTime
        get() = parseDateAndTime(date, endTime)

    val isCompleted: Boolean get() = status == AppConstants.STATUS_COMPLETED
    val isMissed: Boolean get() = status == AppConstants.STATUS_MISSED
    val isUpcoming: Boolean get() = status == AppConstants.STATUS_UPCOMING
    val isRunning: Boolean get() = status == AppConstants.STATUS_RUNNING
    val isSkipped: Boolean get() = status == AppConstants.STATUS_SKIPPED
    val isCritical: Boolean get() = priority == "Critical"
    val isImportant: Boolean get() = priority == "Important"

    val durationMinutes: Int
        get() {
            val diff = Duration.between(startDateTime, endDateTime).toMinutes().toInt()
            return if (diff > 0) diff else 0
        }

    fun overlapsWith(other: Task): Boolean {
        if (date != other.date) return false
        val thisStart = startDateTime
        val thisEnd = endDateTime
        val otherStart = other.startDateTime
        val otherEnd = other.endDateTime
        return thisStart.isBefore(otherEnd) && otherStart.isBefore(thisEnd)
    }

    fun toMap(): Map<String, Any?> = buildMap {
        if (id != null) put("id", id)
        put("title", title)
        put("subject", subject)
        put("start_time", startTime)
        put("end_time", endTime)
        put("date", date)
        put("repeat_type", repeatType)
        put("repeat_days", repeatDays)
        put("priority", priority)
        put("notification_type", notificationType)
        put("notes", notes)
        put("status", status)
        put("created_at", createdAt)
        put("updated_at", updatedAt)
        put("enable_study_lock", if (enableStudyLock) 1 else 0)
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): Task = Task(
            id = (map["id"] as? Number)?.toInt(),
            title = map["title"] as String,
            subject = map["subject"] as? String,
            startTime = map["start_time"] as String,
            endTime = map["end_time"] as String,
            date = map["date"] as String,
            repeatType = (map["repeat_type"] as? String) ?: "Once",
            repeatDays = map["repeat_days"] as? String,
            priority = (map["priority"] as? String) ?: "Normal",
            notificationType = (map["notification_type"] as? String) ?: "Sound + vibration",
            notes = map["notes"] as? String,
            status = (map["status"] as? String) ?: AppConstants.STATUS_UPCOMING,
            createdAt = map["created_at"] as String,
            updatedAt = map["updated_at"] as String,
            enableStudyLock = ((map["enable_study_lock"] as? Number)?.toInt() ?: 0) == 1,
        )

        private fun parseDateAndTime(date: String, time: String): LocalDateTime {
            val d = date.split("-")
            val t = time.split(":")
            return LocalDateTime.of(
                LocalDate.of(d[0].toInt(), d[1].toInt(), d[2].toInt()),
                LocalTime.of(t[0].toInt(), t[1].toInt()),
            )
        }
    }
}

data class Expense(
    val id: Int? = null,
    val amount: Double,
    val category: String,
    val note: String? = null,
    val paymentMethod: String? = null,
    val date: String,
    val time: String? = null,
    val createdAt: String,
    val updatedAt: String,
) {
    fun toMap(): Map<String, Any?> = buildMap {
        if (id != null) put("id", id)
        put("amount", amount)
        put("category", category)
        put("note", note)
        put("payment_method", paymentMethod)
        put("date", date)
        put("time", time)
        put("created_at", createdAt)
        put("updated_at", updatedAt)
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): Expense = Expense(
            id = (map["id"] as? Number)?.toInt(),
            amount = (map["amount"] as Number).toDouble(),
            category = map["category"] as String,
            note = map["note"] as? String,
            paymentMethod = map["payment_method"] as? String,
            date = map["date"] as String,
            time = map["time"] as? String,
            createdAt = map["created_at"] as String,
            updatedAt = map["updated_at"] as String,
        )
    }
}

data class Budget(
    val id: Int? = null,
    val category: String,
    val monthlyLimit: Double,
    val month: String,
) {
    fun toMap(): Map<String, Any?> = buildMap {
        if (id != null) put("id", id)
        put("category", category)
        put("monthly_limit", monthlyLimit)
        put("month", month)
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): Budget = Budget(
            id = (map["id"] as? Number)?.toInt(),
            category = map["category"] as String,
            monthlyLimit = (map["monthly_limit"] as Number).toDouble(),
            month = map["month"] as String,
        )
    }
}

data class BlockedApp(
    val id: Int? = null,
    val packageName: String,
    val appName: String,
    val isBlocked: Boolean = true,
    val category: String? = null,
    val createdAt: String,
) {
    fun toMap(): Map<String, Any?> = buildMap {
        if (id != null) put("id", id)
        put("package_name", packageName)
        put("app_name", appName)
        put("is_blocked", if (isBlocked) 1 else 0)
        put("category", category)
        put("created_at", createdAt)
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): BlockedApp = BlockedApp(
            id = (map["id"] as? Number)?.toInt(),
            packageName = map["package_name"] as String,
            appName = map["app_name"] as String,
            isBlocked = ((map["is_blocked"] as? Number)?.toInt() ?: 1) == 1,
            category = map["category"] as? String,
            createdAt = map["created_at"] as String,
        )
    }
}

data class StudyLockSession(
    val id: Int? = null,
    val taskId: Int? = null,
    val taskTitle: String,
    val startTime: String,
    val endTime: String? = null,
    val plannedDurationMinutes: Int,
    val actualDurationMinutes: Int = 0,
    val status: String,
    val blockedAttemptsCount: Int = 0,
    val createdAt: String,
) {
    val isCompleted: Boolean get() = status == AppConstants.LOCK_STATUS_COMPLETED
    val isSkipped: Boolean get() = status == AppConstants.LOCK_STATUS_SKIPPED
    val isMissed: Boolean get() = status == AppConstants.LOCK_STATUS_MISSED
    val isEndedEarly: Boolean get() = status == AppConstants.LOCK_STATUS_ENDED_EARLY
    val isActive: Boolean get() = status == AppConstants.LOCK_STATUS_ACTIVE

    fun toMap(): Map<String, Any?> = buildMap {
        if (id != null) put("id", id)
        put("task_id", taskId)
        put("task_title", taskTitle)
        put("start_time", startTime)
        put("end_time", endTime)
        put("planned_duration_minutes", plannedDurationMinutes)
        put("actual_duration_minutes", actualDurationMinutes)
        put("status", status)
        put("blocked_attempts_count", blockedAttemptsCount)
        put("created_at", createdAt)
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): StudyLockSession = StudyLockSession(
            id = (map["id"] as? Number)?.toInt(),
            taskId = (map["task_id"] as? Number)?.toInt(),
            taskTitle = map["task_title"] as String,
            startTime = map["start_time"] as String,
            endTime = map["end_time"] as? String,
            plannedDurationMinutes = (map["planned_duration_minutes"] as? Number)?.toInt() ?: 0,
            actualDurationMinutes = (map["actual_duration_minutes"] as? Number)?.toInt() ?: 0,
            status = (map["status"] as? String) ?: AppConstants.LOCK_STATUS_ACTIVE,
            blockedAttemptsCount = (map["blocked_attempts_count"] as? Number)?.toInt() ?: 0,
            createdAt = map["created_at"] as String,
        )
    }
}

data class StudyLockAttempt(
    val id: Int? = null,
    val sessionId: Int? = null,
    val packageName: String,
    val appName: String? = null,
    val timestamp: String,
) {
    fun toMap(): Map<String, Any?> = buildMap {
        if (id != null) put("id", id)
        put("session_id", sessionId)
        put("package_name", packageName)
        put("app_name", appName)
        put("timestamp", timestamp)
    }

    companion object {
        fun fromMap(map: Map<String, Any?>): StudyLockAttempt = StudyLockAttempt(
            id = (map["id"] as? Number)?.toInt(),
            sessionId = (map["session_id"] as? Number)?.toInt(),
            packageName = map["package_name"] as String,
            appName = map["app_name"] as? String,
            timestamp = map["timestamp"] as String,
        )
    }
}

enum class ExpenseGroupBy {
    DAY,
    WEEK,
    MONTH,
}

data class ExpenseGroup(
    val title: String,
    val total: Double,
    val expenses: List<Expense>,
)

data class StudyStreakStats(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalCompleted: Int = 0,
    val totalStudyMinutes: Int = 0,
) {
    val totalStudyHours: Double get() = totalStudyMinutes / 60.0
}

data class DailyExpenseTrend(
    val date: String,
    val total: Double,
)

enum class StudyLockEnforcementMode {
    FULL_BLOCKER,
    SELF_DISCIPLINE,
}

data class PermissionStatus(
    val notification: Boolean = false,
    val exactAlarm: Boolean = false,
    val usageAccess: Boolean = false,
    val accessibility: Boolean = false,
    val overlay: Boolean = false,
    val batteryOptimization: Boolean = false,
) {
    val enforcementMode: StudyLockEnforcementMode
        get() = if ((usageAccess && overlay) || accessibility) {
            StudyLockEnforcementMode.FULL_BLOCKER
        } else {
            StudyLockEnforcementMode.SELF_DISCIPLINE
        }

    val isFullBlockerReady: Boolean
        get() = enforcementMode == StudyLockEnforcementMode.FULL_BLOCKER
}

data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean = false,
)

data class StudyLockLiveState(
    val isActive: Boolean = false,
    val isPaused: Boolean = false,
    val taskId: Int? = null,
    val taskTitle: String = "Study Session",
    val durationMinutes: Int = 25,
    val remainingSeconds: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val blockedAttempts: Int = 0,
    val blockedPackages: List<String> = emptyList(),
)

enum class AppThemeMode(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): AppThemeMode = when (key) {
            "light" -> LIGHT
            "dark" -> DARK
            else -> SYSTEM
        }
    }
}

data class AppSettings(
    val isOnboardingComplete: Boolean = false,
    val currencySymbol: String = AppConstants.DEFAULT_CURRENCY,
    val currencyCode: String = AppConstants.DEFAULT_CURRENCY_CODE,
    val monthlyBudget: Double = AppConstants.DEFAULT_MONTHLY_BUDGET,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val astryxPresetKey: String = "indigo",
    val preAlertEnabled: Boolean = false,
    val preAlertMinutes: Int = AppConstants.DEFAULT_PRE_ALERT_MINUTES,
    val showNextTaskNotification: Boolean = false,
    val userName: String = "",
    val userRole: String = AppConstants.ROLE_STUDENT,
    val studyLockMasterEnabled: Boolean = true,
)
