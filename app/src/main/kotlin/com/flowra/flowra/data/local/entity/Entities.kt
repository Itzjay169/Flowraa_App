package com.flowra.flowra.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.flowra.flowra.domain.model.BlockedApp
import com.flowra.flowra.domain.model.Budget
import com.flowra.flowra.domain.model.Expense
import com.flowra.flowra.domain.model.StudyLockAttempt
import com.flowra.flowra.domain.model.StudyLockSession
import com.flowra.flowra.domain.model.Task

@Entity(
    tableName = "tasks",
    indices = [
        Index(name = "idx_tasks_date", value = ["date"]),
        Index(name = "idx_tasks_status", value = ["status"]),
    ],
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int = 0,
    @ColumnInfo(name = "title")
    val title: String,
    @ColumnInfo(name = "subject")
    val subject: String? = null,
    @ColumnInfo(name = "start_time")
    val startTime: String,
    @ColumnInfo(name = "end_time")
    val endTime: String,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "repeat_type", defaultValue = "'Once'")
    val repeatType: String = "Once",
    @ColumnInfo(name = "repeat_days")
    val repeatDays: String? = null,
    @ColumnInfo(name = "priority", defaultValue = "'Normal'")
    val priority: String = "Normal",
    @ColumnInfo(name = "notification_type", defaultValue = "'Sound + vibration'")
    val notificationType: String = "Sound + vibration",
    @ColumnInfo(name = "notes")
    val notes: String? = null,
    @ColumnInfo(name = "status", defaultValue = "'Upcoming'")
    val status: String = "Upcoming",
    @ColumnInfo(name = "created_at")
    val createdAt: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: String,
    @ColumnInfo(name = "enable_study_lock", defaultValue = "0")
    val enableStudyLock: Int = 0,
) {
    fun toDomain(): Task = Task(
        id = id,
        title = title,
        subject = subject,
        startTime = startTime,
        endTime = endTime,
        date = date,
        repeatType = repeatType,
        repeatDays = repeatDays,
        priority = priority,
        notificationType = notificationType,
        notes = notes,
        status = status,
        createdAt = createdAt,
        updatedAt = updatedAt,
        enableStudyLock = enableStudyLock == 1,
    )

    companion object {
        fun fromDomain(task: Task): TaskEntity = TaskEntity(
            id = task.id ?: 0,
            title = task.title,
            subject = task.subject,
            startTime = task.startTime,
            endTime = task.endTime,
            date = task.date,
            repeatType = task.repeatType,
            repeatDays = task.repeatDays,
            priority = task.priority,
            notificationType = task.notificationType,
            notes = task.notes,
            status = task.status,
            createdAt = task.createdAt,
            updatedAt = task.updatedAt,
            enableStudyLock = if (task.enableStudyLock) 1 else 0,
        )
    }
}

@Entity(
    tableName = "expenses",
    indices = [
        Index(name = "idx_expenses_date", value = ["date"]),
        Index(name = "idx_expenses_category", value = ["category"]),
    ],
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int = 0,
    @ColumnInfo(name = "amount")
    val amount: Double,
    @ColumnInfo(name = "category")
    val category: String,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "payment_method")
    val paymentMethod: String? = null,
    @ColumnInfo(name = "date")
    val date: String,
    @ColumnInfo(name = "time")
    val time: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: String,
) {
    fun toDomain(): Expense = Expense(
        id = id,
        amount = amount,
        category = category,
        note = note,
        paymentMethod = paymentMethod,
        date = date,
        time = time,
        createdAt = createdAt,
        updatedAt = updatedAt,
    )

    companion object {
        fun fromDomain(expense: Expense): ExpenseEntity = ExpenseEntity(
            id = expense.id ?: 0,
            amount = expense.amount,
            category = expense.category,
            note = expense.note,
            paymentMethod = expense.paymentMethod,
            date = expense.date,
            time = expense.time,
            createdAt = expense.createdAt,
            updatedAt = expense.updatedAt,
        )
    }
}

@Entity(
    tableName = "budgets",
    indices = [
        Index(name = "idx_budgets_month", value = ["month"]),
        Index(name = "idx_budgets_cat_month", value = ["category", "month"], unique = true),
    ],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int = 0,
    @ColumnInfo(name = "category")
    val category: String,
    @ColumnInfo(name = "monthly_limit")
    val monthlyLimit: Double,
    @ColumnInfo(name = "month")
    val month: String,
) {
    fun toDomain(): Budget = Budget(
        id = id,
        category = category,
        monthlyLimit = monthlyLimit,
        month = month,
    )

    companion object {
        fun fromDomain(budget: Budget): BudgetEntity = BudgetEntity(
            id = budget.id ?: 0,
            category = budget.category,
            monthlyLimit = budget.monthlyLimit,
            month = budget.month,
        )
    }
}

@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey
    @ColumnInfo(name = "key")
    val key: String,
    @ColumnInfo(name = "value")
    val value: String? = null,
)

@Entity(
    tableName = "blocked_apps",
    indices = [
        Index(name = "idx_blocked_apps_pkg", value = ["package_name"], unique = true),
    ],
)
data class BlockedAppEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int = 0,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "app_name")
    val appName: String,
    @ColumnInfo(name = "is_blocked", defaultValue = "1")
    val isBlocked: Int = 1,
    @ColumnInfo(name = "category")
    val category: String? = null,
    @ColumnInfo(name = "created_at")
    val createdAt: String,
) {
    fun toDomain(): BlockedApp = BlockedApp(
        id = id,
        packageName = packageName,
        appName = appName,
        isBlocked = isBlocked == 1,
        category = category,
        createdAt = createdAt,
    )

    companion object {
        fun fromDomain(app: BlockedApp): BlockedAppEntity = BlockedAppEntity(
            id = app.id ?: 0,
            packageName = app.packageName,
            appName = app.appName,
            isBlocked = if (app.isBlocked) 1 else 0,
            category = app.category,
            createdAt = app.createdAt,
        )
    }
}

@Entity(
    tableName = "study_lock_sessions",
    indices = [
        Index(name = "idx_lock_sessions_task_id", value = ["task_id"]),
        Index(name = "idx_lock_sessions_status", value = ["status"]),
    ],
)
data class StudyLockSessionEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int = 0,
    @ColumnInfo(name = "task_id")
    val taskId: Int? = null,
    @ColumnInfo(name = "task_title")
    val taskTitle: String,
    @ColumnInfo(name = "start_time")
    val startTime: String,
    @ColumnInfo(name = "end_time")
    val endTime: String? = null,
    @ColumnInfo(name = "planned_duration_minutes")
    val plannedDurationMinutes: Int,
    @ColumnInfo(name = "actual_duration_minutes", defaultValue = "0")
    val actualDurationMinutes: Int = 0,
    @ColumnInfo(name = "status")
    val status: String,
    @ColumnInfo(name = "blocked_attempts_count", defaultValue = "0")
    val blockedAttemptsCount: Int = 0,
    @ColumnInfo(name = "created_at")
    val createdAt: String,
) {
    fun toDomain(): StudyLockSession = StudyLockSession(
        id = id,
        taskId = taskId,
        taskTitle = taskTitle,
        startTime = startTime,
        endTime = endTime,
        plannedDurationMinutes = plannedDurationMinutes,
        actualDurationMinutes = actualDurationMinutes,
        status = status,
        blockedAttemptsCount = blockedAttemptsCount,
        createdAt = createdAt,
    )

    companion object {
        fun fromDomain(session: StudyLockSession): StudyLockSessionEntity =
            StudyLockSessionEntity(
                id = session.id ?: 0,
                taskId = session.taskId,
                taskTitle = session.taskTitle,
                startTime = session.startTime,
                endTime = session.endTime,
                plannedDurationMinutes = session.plannedDurationMinutes,
                actualDurationMinutes = session.actualDurationMinutes,
                status = session.status,
                blockedAttemptsCount = session.blockedAttemptsCount,
                createdAt = session.createdAt,
            )
    }
}

@Entity(tableName = "study_lock_attempts")
data class StudyLockAttemptEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Int = 0,
    @ColumnInfo(name = "session_id")
    val sessionId: Int? = null,
    @ColumnInfo(name = "package_name")
    val packageName: String,
    @ColumnInfo(name = "app_name")
    val appName: String? = null,
    @ColumnInfo(name = "timestamp")
    val timestamp: String,
) {
    fun toDomain(): StudyLockAttempt = StudyLockAttempt(
        id = id,
        sessionId = sessionId,
        packageName = packageName,
        appName = appName,
        timestamp = timestamp,
    )

    companion object {
        fun fromDomain(attempt: StudyLockAttempt): StudyLockAttemptEntity =
            StudyLockAttemptEntity(
                id = attempt.id ?: 0,
                sessionId = attempt.sessionId,
                packageName = attempt.packageName,
                appName = attempt.appName,
                timestamp = attempt.timestamp,
            )
    }
}
