package com.flowra.flowra.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.flowra.flowra.data.local.entity.BlockedAppEntity
import com.flowra.flowra.data.local.entity.BudgetEntity
import com.flowra.flowra.data.local.entity.ExpenseEntity
import com.flowra.flowra.data.local.entity.SettingEntity
import com.flowra.flowra.data.local.entity.StudyLockAttemptEntity
import com.flowra.flowra.data.local.entity.StudyLockSessionEntity
import com.flowra.flowra.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow

data class StatusCountTuple(
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "count") val count: Int,
)

data class CategoryTotalTuple(
    @ColumnInfo(name = "category") val category: String,
    @ColumnInfo(name = "total") val total: Double,
)

data class DailyTotalTuple(
    @ColumnInfo(name = "date") val date: String,
    @ColumnInfo(name = "total") val total: Double,
)

@Dao
interface TaskDao {
    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity): Int

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Int): Int

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): TaskEntity?

    @Query("SELECT * FROM tasks WHERE date = :date ORDER BY start_time ASC")
    suspend fun getByDate(date: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE date = :date ORDER BY start_time ASC")
    fun observeByDate(date: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE date >= :startDate AND date <= :endDate ORDER BY date ASC, start_time ASC")
    suspend fun getByDateRange(startDate: String, endDate: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE date >= :today AND status IN ('Upcoming', 'Running') ORDER BY date ASC, start_time ASC LIMIT 20")
    suspend fun getUpcomingTasks(today: String): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE date >= :today AND status IN ('Upcoming', 'Running') ORDER BY date ASC, start_time ASC")
    suspend fun getAllFutureActiveTasks(today: String): List<TaskEntity>

    @Query("SELECT * FROM tasks ORDER BY date DESC, start_time ASC")
    suspend fun getAll(): List<TaskEntity>

    @Query("UPDATE tasks SET status = :status, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: Int, status: String, updatedAt: String): Int

    @Query("SELECT status, COUNT(*) as count FROM tasks WHERE date = :date GROUP BY status")
    suspend fun getStatsForDate(date: String): List<StatusCountTuple>

    @Query("SELECT status, COUNT(*) as count FROM tasks WHERE date LIKE :monthPattern GROUP BY status")
    suspend fun getStatsForMonth(monthPattern: String): List<StatusCountTuple>

    @Query(
        "UPDATE tasks SET status = 'Missed', updated_at = :updatedAt " +
            "WHERE (date < :today OR (date = :today AND end_time <= :currentTime)) " +
            "AND status IN ('Upcoming', 'Running')"
    )
    suspend fun markOverdueTasks(today: String, currentTime: String, updatedAt: String): Int

    @Query("SELECT DISTINCT date FROM tasks WHERE status = 'Completed' ORDER BY date DESC")
    suspend fun getDistinctCompletedDatesDesc(): List<String>

    @Query("SELECT * FROM tasks WHERE status = 'Completed'")
    suspend fun getCompletedTasks(): List<TaskEntity>

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Insert
    suspend fun insert(expense: ExpenseEntity): Long

    @Update
    suspend fun update(expense: ExpenseEntity): Int

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteById(id: Int): Int

    @Query("SELECT * FROM expenses WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): ExpenseEntity?

    @Query("SELECT * FROM expenses WHERE date = :date ORDER BY time DESC, created_at DESC")
    suspend fun getByDate(date: String): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE date >= :startDate AND date <= :endDate ORDER BY date DESC, time DESC, created_at DESC")
    suspend fun getByDateRange(startDate: String, endDate: String): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE date LIKE :monthPattern ORDER BY date DESC, time DESC, created_at DESC")
    suspend fun getByMonth(monthPattern: String): List<ExpenseEntity>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE date = :date")
    suspend fun getTotalForDate(date: String): Double

    @Query("SELECT COALESCE(SUM(amount), 0) FROM expenses WHERE date LIKE :monthPattern")
    suspend fun getTotalForMonth(monthPattern: String): Double

    @Query("SELECT category, SUM(amount) as total FROM expenses WHERE date LIKE :monthPattern GROUP BY category ORDER BY total DESC")
    suspend fun getByCategoryForMonth(monthPattern: String): List<CategoryTotalTuple>

    @Query("SELECT date, SUM(amount) as total FROM expenses WHERE date >= :startDate AND date <= :endDate GROUP BY date ORDER BY date ASC")
    suspend fun getDailyTrend(startDate: String, endDate: String): List<DailyTotalTuple>

    @Query("SELECT * FROM expenses ORDER BY date DESC, time DESC, created_at DESC")
    suspend fun getAll(): List<ExpenseEntity>

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets WHERE category = :category AND month = :month LIMIT 1")
    suspend fun getForCategory(category: String, month: String): BudgetEntity?

    @Query("SELECT * FROM budgets WHERE month = :month")
    suspend fun getForMonth(month: String): List<BudgetEntity>

    @Insert
    suspend fun insert(budget: BudgetEntity): Long

    @Query("UPDATE budgets SET monthly_limit = :monthlyLimit WHERE category = :category AND month = :month")
    suspend fun updateLimit(category: String, month: String, monthlyLimit: Double): Int

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}

@Dao
interface SettingDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun set(setting: SettingEntity)

    @Query("SELECT value FROM settings WHERE `key` = :key LIMIT 1")
    suspend fun get(key: String): String?

    @Query("DELETE FROM settings")
    suspend fun deleteAll()
}

@Dao
interface BlockedAppDao {
    @Query("SELECT * FROM blocked_apps ORDER BY app_name ASC")
    suspend fun getAll(): List<BlockedAppEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(app: BlockedAppEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(app: BlockedAppEntity): Long

    @Update
    suspend fun update(app: BlockedAppEntity): Int

    @Query("UPDATE blocked_apps SET is_blocked = :isBlocked WHERE id = :id")
    suspend fun toggleBlocked(id: Int, isBlocked: Int): Int

    @Query("DELETE FROM blocked_apps WHERE id = :id")
    suspend fun deleteById(id: Int): Int

    @Query("DELETE FROM blocked_apps")
    suspend fun deleteAll()
}

@Dao
interface StudyLockSessionDao {
    @Insert
    suspend fun insert(session: StudyLockSessionEntity): Long

    @Update
    suspend fun update(session: StudyLockSessionEntity): Int

    @Query("SELECT * FROM study_lock_sessions ORDER BY created_at DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 50): List<StudyLockSessionEntity>

    @Query("SELECT * FROM study_lock_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Int): StudyLockSessionEntity?

    @Query("SELECT * FROM study_lock_sessions WHERE status = 'active' ORDER BY id DESC LIMIT 1")
    suspend fun getLatestActive(): StudyLockSessionEntity?

    @Query("UPDATE study_lock_sessions SET blocked_attempts_count = blocked_attempts_count + 1 WHERE id = :sessionId")
    suspend fun incrementBlockedAttempts(sessionId: Int): Int

    @Query(
        "UPDATE study_lock_sessions SET end_time = :endTime, actual_duration_minutes = :actualMinutes, " +
            "status = :status, blocked_attempts_count = :blockedCount WHERE id = :id"
    )
    suspend fun completeSession(
        id: Int,
        endTime: String,
        actualMinutes: Int,
        status: String,
        blockedCount: Int,
    ): Int

    @Query("DELETE FROM study_lock_sessions")
    suspend fun deleteAll()
}

@Dao
interface StudyLockAttemptDao {
    @Insert
    suspend fun insert(attempt: StudyLockAttemptEntity): Long

    @Query("SELECT * FROM study_lock_attempts WHERE session_id = :sessionId ORDER BY timestamp DESC")
    suspend fun getBySessionId(sessionId: Int): List<StudyLockAttemptEntity>

    @Query("SELECT * FROM study_lock_attempts ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 100): List<StudyLockAttemptEntity>

    @Query("DELETE FROM study_lock_attempts")
    suspend fun deleteAll()
}
