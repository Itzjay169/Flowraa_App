package com.flowra.flowra.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.data.local.dao.BlockedAppDao
import com.flowra.flowra.data.local.dao.BudgetDao
import com.flowra.flowra.data.local.dao.ExpenseDao
import com.flowra.flowra.data.local.dao.SettingDao
import com.flowra.flowra.data.local.dao.StudyLockAttemptDao
import com.flowra.flowra.data.local.dao.StudyLockSessionDao
import com.flowra.flowra.data.local.dao.TaskDao
import com.flowra.flowra.data.local.entity.BlockedAppEntity
import com.flowra.flowra.data.local.entity.BudgetEntity
import com.flowra.flowra.data.local.entity.ExpenseEntity
import com.flowra.flowra.data.local.entity.SettingEntity
import com.flowra.flowra.data.local.entity.StudyLockAttemptEntity
import com.flowra.flowra.data.local.entity.StudyLockSessionEntity
import com.flowra.flowra.data.local.entity.TaskEntity
import java.time.LocalDateTime

@Database(
    entities = [
        TaskEntity::class,
        ExpenseEntity::class,
        BudgetEntity::class,
        SettingEntity::class,
        BlockedAppEntity::class,
        StudyLockSessionEntity::class,
        StudyLockAttemptEntity::class,
    ],
    version = AppConstants.DATABASE_VERSION,
    exportSchema = true,
)
abstract class FlowraaDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun budgetDao(): BudgetDao
    abstract fun settingDao(): SettingDao
    abstract fun blockedAppDao(): BlockedAppDao
    abstract fun studyLockSessionDao(): StudyLockSessionDao
    abstract fun studyLockAttemptDao(): StudyLockAttemptDao

    suspend fun clearAllAndReseedDefaults() {
        withTransaction {
            taskDao().deleteAll()
            expenseDao().deleteAll()
            budgetDao().deleteAll()
            settingDao().deleteAll()
            studyLockSessionDao().deleteAll()
            studyLockAttemptDao().deleteAll()
            blockedAppDao().deleteAll()

            val now = LocalDateTime.now().toString()
            AppConstants.defaultBlockedApps.forEach { spec ->
                blockedAppDao().insertIgnore(
                    BlockedAppEntity(
                        packageName = spec.packageName,
                        appName = spec.appName,
                        isBlocked = 1,
                        category = spec.category,
                        createdAt = now,
                    ),
                )
            }
        }
    }

    companion object {
        fun seedDefaultBlockedAppsSync(db: SupportSQLiteDatabase) {
            val now = LocalDateTime.now().toString()
            AppConstants.defaultBlockedApps.forEach { spec ->
                val values = ContentValues().apply {
                    put("package_name", spec.packageName)
                    put("app_name", spec.appName)
                    put("is_blocked", 1)
                    put("category", spec.category)
                    put("created_at", now)
                }
                db.insert("blocked_apps", SQLiteDatabase.CONFLICT_IGNORE, values)
            }
        }
    }
}

object FlowraaDatabaseCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        FlowraaDatabase.seedDefaultBlockedAppsSync(db)
    }
}

/**
 * Migrates legacy sqflite databases (v1, v2, v3) directly to Room v4 while preserving all user data
 * and aligning column nullability, defaults, and index definitions with Room's schema validator.
 */
object FlowraaDatabaseMigrations {
    val MIGRATION_1_4 = object : Migration(1, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            migrateFromVersion(db, oldVersion = 1)
        }
    }

    val MIGRATION_2_4 = object : Migration(2, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            migrateFromVersion(db, oldVersion = 2)
        }
    }

    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            migrateFromVersion(db, oldVersion = 3)
        }
    }

    val ALL_MIGRATIONS = arrayOf(MIGRATION_1_4, MIGRATION_2_4, MIGRATION_3_4)

    private fun migrateFromVersion(db: SupportSQLiteDatabase, oldVersion: Int) {
        // 1. Rebuild tasks table so NOT NULL primary key and column defaults match Room v4
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `tasks_v4` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `subject` TEXT,
                `start_time` TEXT NOT NULL,
                `end_time` TEXT NOT NULL,
                `date` TEXT NOT NULL,
                `repeat_type` TEXT NOT NULL DEFAULT 'Once',
                `repeat_days` TEXT,
                `priority` TEXT NOT NULL DEFAULT 'Normal',
                `notification_type` TEXT NOT NULL DEFAULT 'Sound + vibration',
                `notes` TEXT,
                `status` TEXT NOT NULL DEFAULT 'Upcoming',
                `created_at` TEXT NOT NULL,
                `updated_at` TEXT NOT NULL,
                `enable_study_lock` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        val hasStudyLockColumn = hasColumn(db, "tasks", "enable_study_lock")
        val studyLockExpr = if (hasStudyLockColumn) "COALESCE(enable_study_lock, 0)" else "0"
        if (tableExists(db, "tasks")) {
            db.execSQL(
                """
                INSERT INTO `tasks_v4` (
                    id, title, subject, start_time, end_time, date,
                    repeat_type, repeat_days, priority, notification_type,
                    notes, status, created_at, updated_at, enable_study_lock
                )
                SELECT
                    id,
                    title,
                    subject,
                    start_time,
                    end_time,
                    date,
                    COALESCE(repeat_type, 'Once'),
                    repeat_days,
                    COALESCE(priority, 'Normal'),
                    COALESCE(notification_type, 'Sound + vibration'),
                    notes,
                    COALESCE(status, 'Upcoming'),
                    created_at,
                    updated_at,
                    $studyLockExpr
                FROM `tasks`
                WHERE id IS NOT NULL
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE `tasks`")
        }
        db.execSQL("ALTER TABLE `tasks_v4` RENAME TO `tasks`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_tasks_date` ON `tasks` (`date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_tasks_status` ON `tasks` (`status`)")

        // 2. Rebuild expenses table (v1 might lack `time`)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `expenses_v4` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `amount` REAL NOT NULL,
                `category` TEXT NOT NULL,
                `note` TEXT,
                `payment_method` TEXT,
                `date` TEXT NOT NULL,
                `time` TEXT,
                `created_at` TEXT NOT NULL,
                `updated_at` TEXT NOT NULL
            )
            """.trimIndent(),
        )
        val timeExpr = if (oldVersion >= 2 && hasColumn(db, "expenses", "time")) "time" else "NULL"
        if (tableExists(db, "expenses")) {
            db.execSQL(
                """
                INSERT INTO `expenses_v4` (
                    id, amount, category, note, payment_method, date, time, created_at, updated_at
                )
                SELECT
                    id, amount, category, note, payment_method, date, $timeExpr, created_at, updated_at
                FROM `expenses`
                WHERE id IS NOT NULL
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE `expenses`")
        }
        db.execSQL("ALTER TABLE `expenses_v4` RENAME TO `expenses`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_expenses_date` ON `expenses` (`date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_expenses_category` ON `expenses` (`category`)")

        // 3. Rebuild budgets table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `budgets_v4` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `category` TEXT NOT NULL,
                `monthly_limit` REAL NOT NULL,
                `month` TEXT NOT NULL
            )
            """.trimIndent(),
        )
        if (tableExists(db, "budgets")) {
            db.execSQL(
                """
                INSERT OR IGNORE INTO `budgets_v4` (id, category, monthly_limit, month)
                SELECT id, category, monthly_limit, month
                FROM `budgets`
                WHERE id IS NOT NULL
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE `budgets`")
        }
        db.execSQL("ALTER TABLE `budgets_v4` RENAME TO `budgets`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_budgets_month` ON `budgets` (`month`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `idx_budgets_cat_month` ON `budgets` (`category`, `month`)")

        // 4. Rebuild settings table (key NOT NULL)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `settings_v4` (
                `key` TEXT NOT NULL,
                `value` TEXT,
                PRIMARY KEY(`key`)
            )
            """.trimIndent(),
        )
        if (tableExists(db, "settings")) {
            db.execSQL(
                """
                INSERT OR REPLACE INTO `settings_v4` (`key`, `value`)
                SELECT `key`, `value` FROM `settings` WHERE `key` IS NOT NULL
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE `settings`")
        }
        db.execSQL("ALTER TABLE `settings_v4` RENAME TO `settings`")

        // 5. Rebuild blocked_apps (replaces inline UNIQUE autoindex with named unique idx_blocked_apps_pkg)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `blocked_apps_v4` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `package_name` TEXT NOT NULL,
                `app_name` TEXT NOT NULL,
                `is_blocked` INTEGER NOT NULL DEFAULT 1,
                `category` TEXT,
                `created_at` TEXT NOT NULL
            )
            """.trimIndent(),
        )
        val blockedCountBefore: Int
        if (tableExists(db, "blocked_apps")) {
            db.execSQL(
                """
                INSERT OR IGNORE INTO `blocked_apps_v4` (
                    id, package_name, app_name, is_blocked, category, created_at
                )
                SELECT
                    id, package_name, app_name, COALESCE(is_blocked, 1), category, created_at
                FROM `blocked_apps`
                WHERE id IS NOT NULL
                """.trimIndent(),
            )
            blockedCountBefore = countRows(db, "blocked_apps_v4")
            db.execSQL("DROP TABLE `blocked_apps`")
        } else {
            blockedCountBefore = 0
        }
        db.execSQL("ALTER TABLE `blocked_apps_v4` RENAME TO `blocked_apps`")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `idx_blocked_apps_pkg` ON `blocked_apps` (`package_name`)")
        if (blockedCountBefore == 0) {
            FlowraaDatabase.seedDefaultBlockedAppsSync(db)
        }

        // 6. Rebuild study_lock_sessions
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `study_lock_sessions_v4` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `task_id` INTEGER,
                `task_title` TEXT NOT NULL,
                `start_time` TEXT NOT NULL,
                `end_time` TEXT,
                `planned_duration_minutes` INTEGER NOT NULL,
                `actual_duration_minutes` INTEGER NOT NULL DEFAULT 0,
                `status` TEXT NOT NULL,
                `blocked_attempts_count` INTEGER NOT NULL DEFAULT 0,
                `created_at` TEXT NOT NULL
            )
            """.trimIndent(),
        )
        if (tableExists(db, "study_lock_sessions")) {
            db.execSQL(
                """
                INSERT INTO `study_lock_sessions_v4` (
                    id, task_id, task_title, start_time, end_time,
                    planned_duration_minutes, actual_duration_minutes,
                    status, blocked_attempts_count, created_at
                )
                SELECT
                    id, task_id, task_title, start_time, end_time,
                    planned_duration_minutes,
                    COALESCE(actual_duration_minutes, 0),
                    status,
                    COALESCE(blocked_attempts_count, 0),
                    created_at
                FROM `study_lock_sessions`
                WHERE id IS NOT NULL
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE `study_lock_sessions`")
        }
        db.execSQL("ALTER TABLE `study_lock_sessions_v4` RENAME TO `study_lock_sessions`")
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_lock_sessions_task_id` ON `study_lock_sessions` (`task_id`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `idx_lock_sessions_status` ON `study_lock_sessions` (`status`)")

        // 7. Rebuild study_lock_attempts
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `study_lock_attempts_v4` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `session_id` INTEGER,
                `package_name` TEXT NOT NULL,
                `app_name` TEXT,
                `timestamp` TEXT NOT NULL
            )
            """.trimIndent(),
        )
        if (tableExists(db, "study_lock_attempts")) {
            db.execSQL(
                """
                INSERT INTO `study_lock_attempts_v4` (
                    id, session_id, package_name, app_name, timestamp
                )
                SELECT
                    id, session_id, package_name, app_name, timestamp
                FROM `study_lock_attempts`
                WHERE id IS NOT NULL
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE `study_lock_attempts`")
        }
        db.execSQL("ALTER TABLE `study_lock_attempts_v4` RENAME TO `study_lock_attempts`")
    }

    private fun tableExists(db: SupportSQLiteDatabase, tableName: String): Boolean {
        db.query("SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?", arrayOf(tableName)).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    private fun hasColumn(db: SupportSQLiteDatabase, tableName: String, columnName: String): Boolean {
        if (!tableExists(db, tableName)) return false
        db.query("PRAGMA table_info(`$tableName`)").use { cursor ->
            val nameIdx = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIdx >= 0 && cursor.getString(nameIdx) == columnName) {
                    return true
                }
            }
        }
        return false
    }

    private fun countRows(db: SupportSQLiteDatabase, tableName: String): Int {
        db.query("SELECT COUNT(*) FROM `$tableName`").use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }
}

/**
 * Replicates legacy DatabaseService._initDb() copy from timecash.db -> flowra.db
 * if flowra.db does not exist yet.
 */
object LegacyDatabaseFileMigrator {
    fun migrateTimecashIfNeeded(context: Context) {
        runCatching {
            val flowraDb = context.getDatabasePath(AppConstants.DATABASE_NAME)
            val legacyDb = context.getDatabasePath(AppConstants.LEGACY_DATABASE_NAME)
            if (!flowraDb.exists() && legacyDb.exists()) {
                flowraDb.parentFile?.mkdirs()
                legacyDb.copyTo(flowraDb, overwrite = false)
            }
        }
    }
}
