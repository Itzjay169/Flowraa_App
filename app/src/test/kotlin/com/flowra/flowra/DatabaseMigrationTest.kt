package com.flowra.flowra

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.data.local.FlowraaDatabase
import com.flowra.flowra.data.local.FlowraaDatabaseCallback
import com.flowra.flowra.data.local.FlowraaDatabaseMigrations
import com.flowra.flowra.data.local.LegacyDatabaseFileMigrator
import com.flowra.flowra.data.local.entity.BudgetEntity
import com.flowra.flowra.data.local.entity.ExpenseEntity
import com.flowra.flowra.data.local.entity.StudyLockAttemptEntity
import com.flowra.flowra.data.local.entity.StudyLockSessionEntity
import com.flowra.flowra.data.local.entity.TaskEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class DatabaseMigrationTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(AppConstants.DATABASE_NAME)
        context.deleteDatabase(AppConstants.LEGACY_DATABASE_NAME)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(AppConstants.DATABASE_NAME)
        context.deleteDatabase(AppConstants.LEGACY_DATABASE_NAME)
    }

    @Test
    fun freshDatabaseSeedsDefaultBlockedAppsAndSupportsCrudAndClear() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, FlowraaDatabase::class.java)
            .addCallback(FlowraaDatabaseCallback)
            .allowMainThreadQueries()
            .build()

        try {
            // Force Room to open DB and run onCreate callback
            val seeded = db.blockedAppDao().getAll()
            assertEquals(10, seeded.size)
            assertTrue(seeded.all { it.isBlocked == 1 })
            assertTrue(seeded.any { it.packageName == "com.google.android.youtube" && it.appName == "YouTube" })

            val taskId = db.taskDao().insert(
                TaskEntity(
                    title = "Linear Algebra",
                    subject = "Study",
                    startTime = "09:00",
                    endTime = "10:30",
                    date = "2026-10-15",
                    createdAt = "2026-10-15T08:00:00",
                    updatedAt = "2026-10-15T08:00:00",
                    enableStudyLock = 1,
                ),
            ).toInt()
            assertNotNull(db.taskDao().getById(taskId))

            db.expenseDao().insert(
                ExpenseEntity(
                    amount = 120.5,
                    category = "Food",
                    note = "Lunch",
                    paymentMethod = "UPI",
                    date = "2026-10-15",
                    time = "13:00",
                    createdAt = "2026-10-15T13:00:00",
                    updatedAt = "2026-10-15T13:00:00",
                ),
            )
            assertEquals(120.5, db.expenseDao().getTotalForDate("2026-10-15"), 0.001)

            db.budgetDao().insert(BudgetEntity(category = "Food", monthlyLimit = 2500.0, month = "2026-10"))
            assertEquals(2500.0, db.budgetDao().getForCategory("Food", "2026-10")!!.monthlyLimit, 0.001)

            val sessionId = db.studyLockSessionDao().insert(
                StudyLockSessionEntity(
                    taskId = taskId,
                    taskTitle = "Linear Algebra",
                    startTime = "2026-10-15T09:00:00",
                    plannedDurationMinutes = 90,
                    status = "active",
                    createdAt = "2026-10-15T09:00:00",
                ),
            ).toInt()
            db.studyLockAttemptDao().insert(
                StudyLockAttemptEntity(
                    sessionId = sessionId,
                    packageName = "com.instagram.android",
                    appName = "Instagram",
                    timestamp = "2026-10-15T09:10:00",
                ),
            )
            assertEquals(1, db.studyLockAttemptDao().getBySessionId(sessionId).size)

            db.clearAllAndReseedDefaults()
            assertTrue(db.taskDao().getAll().isEmpty())
            assertTrue(db.expenseDao().getAll().isEmpty())
            assertEquals(10, db.blockedAppDao().getAll().size)
        } finally {
            db.close()
        }
    }

    @Test
    fun legacySqfliteV3DatabaseMigratesToV4PreservingAllData() = runBlocking {
        val dbFile = context.getDatabasePath(AppConstants.DATABASE_NAME)
        dbFile.parentFile?.mkdirs()

        // Build authentic Flutter sqflite v3 database
        val helper = object : SQLiteOpenHelper(context, AppConstants.DATABASE_NAME, null, 3) {
            override fun onCreate(sqDb: SQLiteDatabase) {
                sqDb.execSQL(
                    """
                    CREATE TABLE tasks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        title TEXT NOT NULL,
                        subject TEXT,
                        start_time TEXT NOT NULL,
                        end_time TEXT NOT NULL,
                        date TEXT NOT NULL,
                        repeat_type TEXT NOT NULL DEFAULT 'Once',
                        repeat_days TEXT,
                        priority TEXT NOT NULL DEFAULT 'Normal',
                        notification_type TEXT NOT NULL DEFAULT 'Sound + vibration',
                        notes TEXT,
                        status TEXT NOT NULL DEFAULT 'Upcoming',
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL,
                        enable_study_lock INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent(),
                )
                sqDb.execSQL(
                    """
                    CREATE TABLE expenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        amount REAL NOT NULL,
                        category TEXT NOT NULL,
                        note TEXT,
                        payment_method TEXT,
                        date TEXT NOT NULL,
                        time TEXT,
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                sqDb.execSQL(
                    """
                    CREATE TABLE budgets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        category TEXT NOT NULL,
                        monthly_limit REAL NOT NULL,
                        month TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                sqDb.execSQL("CREATE TABLE settings (key TEXT PRIMARY KEY, value TEXT)")
                sqDb.execSQL(
                    """
                    CREATE TABLE blocked_apps (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        package_name TEXT NOT NULL UNIQUE,
                        app_name TEXT NOT NULL,
                        is_blocked INTEGER NOT NULL DEFAULT 1,
                        category TEXT,
                        created_at TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                sqDb.execSQL(
                    """
                    CREATE TABLE study_lock_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        task_id INTEGER,
                        task_title TEXT NOT NULL,
                        start_time TEXT NOT NULL,
                        end_time TEXT,
                        planned_duration_minutes INTEGER NOT NULL,
                        actual_duration_minutes INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL,
                        blocked_attempts_count INTEGER NOT NULL DEFAULT 0,
                        created_at TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                sqDb.execSQL(
                    """
                    CREATE TABLE study_lock_attempts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        session_id INTEGER,
                        package_name TEXT NOT NULL,
                        app_name TEXT,
                        timestamp TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                sqDb.execSQL("CREATE INDEX idx_tasks_date ON tasks(date)")
                sqDb.execSQL("CREATE INDEX idx_tasks_status ON tasks(status)")
                sqDb.execSQL("CREATE INDEX idx_expenses_date ON expenses(date)")
                sqDb.execSQL("CREATE INDEX idx_expenses_category ON expenses(category)")
                sqDb.execSQL("CREATE INDEX idx_budgets_month ON budgets(month)")
                sqDb.execSQL("CREATE UNIQUE INDEX idx_budgets_cat_month ON budgets(category, month)")
                sqDb.execSQL("CREATE INDEX idx_lock_sessions_task_id ON study_lock_sessions(task_id)")
                sqDb.execSQL("CREATE INDEX idx_lock_sessions_status ON study_lock_sessions(status)")
                sqDb.execSQL("CREATE INDEX idx_blocked_apps_pkg ON blocked_apps(package_name)")

                sqDb.execSQL(
                    "INSERT INTO tasks (id, title, subject, start_time, end_time, date, created_at, updated_at, enable_study_lock) " +
                        "VALUES (7, 'Legacy Physics', 'Study', '10:00', '11:30', '2026-10-12', 't1', 't1', 1)",
                )
                sqDb.execSQL(
                    "INSERT INTO expenses (id, amount, category, note, payment_method, date, time, created_at, updated_at) " +
                        "VALUES (3, 350.0, 'College', 'Textbooks', 'Card', '2026-10-12', '12:15', 't1', 't1')",
                )
                sqDb.execSQL("INSERT INTO budgets (id, category, monthly_limit, month) VALUES (2, 'Overall', 6000.0, '2026-10')")
                sqDb.execSQL("INSERT INTO settings (key, value) VALUES ('legacy_k', 'legacy_v')")
                sqDb.execSQL(
                    "INSERT INTO blocked_apps (id, package_name, app_name, is_blocked, category, created_at) " +
                        "VALUES (11, 'com.example.distractor', 'Distractor', 0, 'Custom', 't1')",
                )
                sqDb.execSQL(
                    "INSERT INTO study_lock_sessions (id, task_id, task_title, start_time, planned_duration_minutes, actual_duration_minutes, status, blocked_attempts_count, created_at) " +
                        "VALUES (5, 7, 'Legacy Physics', 't1', 45, 45, 'completed', 2, 't1')",
                )
                sqDb.execSQL(
                    "INSERT INTO study_lock_attempts (id, session_id, package_name, app_name, timestamp) " +
                        "VALUES (9, 5, 'com.example.distractor', 'Distractor', 't2')",
                )
            }

            override fun onUpgrade(sqDb: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper.writableDatabase.close()
        helper.close()

        val roomDb = Room.databaseBuilder(context, FlowraaDatabase::class.java, AppConstants.DATABASE_NAME)
            .addMigrations(*FlowraaDatabaseMigrations.ALL_MIGRATIONS)
            .addCallback(FlowraaDatabaseCallback)
            .allowMainThreadQueries()
            .build()

        try {
            val task = roomDb.taskDao().getById(7)
            assertNotNull(task)
            assertEquals("Legacy Physics", task!!.title)
            assertEquals(1, task.enableStudyLock)

            val expense = roomDb.expenseDao().getById(3)
            assertNotNull(expense)
            assertEquals(350.0, expense!!.amount, 0.001)
            assertEquals("12:15", expense.time)

            assertEquals(6000.0, roomDb.budgetDao().getForCategory("Overall", "2026-10")!!.monthlyLimit, 0.001)
            assertEquals("legacy_v", roomDb.settingDao().get("legacy_k"))

            val blocked = roomDb.blockedAppDao().getAll()
            assertEquals(1, blocked.size)
            assertEquals("com.example.distractor", blocked[0].packageName)
            assertEquals(0, blocked[0].isBlocked)

            val sessions = roomDb.studyLockSessionDao().getRecent(10)
            assertEquals(1, sessions.size)
            assertEquals("completed", sessions[0].status)
            assertEquals(2, sessions[0].blockedAttemptsCount)

            val attempts = roomDb.studyLockAttemptDao().getBySessionId(5)
            assertEquals(1, attempts.size)
            assertEquals("com.example.distractor", attempts[0].packageName)
        } finally {
            roomDb.close()
        }
    }

    @Test
    fun legacyTimecashV1CopiesToFlowraDbAndMigratesToV4() = runBlocking {
        val helper = object : SQLiteOpenHelper(context, AppConstants.LEGACY_DATABASE_NAME, null, 1) {
            override fun onCreate(sqDb: SQLiteDatabase) {
                sqDb.execSQL(
                    """
                    CREATE TABLE tasks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        title TEXT NOT NULL,
                        subject TEXT,
                        start_time TEXT NOT NULL,
                        end_time TEXT NOT NULL,
                        date TEXT NOT NULL,
                        repeat_type TEXT NOT NULL DEFAULT 'Once',
                        repeat_days TEXT,
                        priority TEXT NOT NULL DEFAULT 'Normal',
                        notification_type TEXT NOT NULL DEFAULT 'Sound + vibration',
                        notes TEXT,
                        status TEXT NOT NULL DEFAULT 'Upcoming',
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                sqDb.execSQL(
                    """
                    CREATE TABLE expenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        amount REAL NOT NULL,
                        category TEXT NOT NULL,
                        note TEXT,
                        payment_method TEXT,
                        date TEXT NOT NULL,
                        created_at TEXT NOT NULL,
                        updated_at TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
                sqDb.execSQL(
                    "CREATE TABLE budgets (id INTEGER PRIMARY KEY AUTOINCREMENT, category TEXT NOT NULL, monthly_limit REAL NOT NULL, month TEXT NOT NULL)",
                )
                sqDb.execSQL("CREATE TABLE settings (key TEXT PRIMARY KEY, value TEXT)")
                sqDb.execSQL(
                    "INSERT INTO tasks (id, title, start_time, end_time, date, created_at, updated_at) " +
                        "VALUES (1, 'Timecash Task', '08:00', '09:00', '2026-01-01', 't0', 't0')",
                )
                sqDb.execSQL(
                    "INSERT INTO expenses (id, amount, category, date, created_at, updated_at) " +
                        "VALUES (1, 99.0, 'Food', '2026-01-01', 't0', 't0')",
                )
            }

            override fun onUpgrade(sqDb: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        helper.writableDatabase.close()
        helper.close()

        LegacyDatabaseFileMigrator.migrateTimecashIfNeeded(context)
        assertTrue(context.getDatabasePath(AppConstants.DATABASE_NAME).exists())

        val roomDb = Room.databaseBuilder(context, FlowraaDatabase::class.java, AppConstants.DATABASE_NAME)
            .addMigrations(*FlowraaDatabaseMigrations.ALL_MIGRATIONS)
            .addCallback(FlowraaDatabaseCallback)
            .allowMainThreadQueries()
            .build()

        try {
            val task = roomDb.taskDao().getById(1)
            assertNotNull(task)
            assertEquals("Timecash Task", task!!.title)
            assertEquals(0, task.enableStudyLock)

            val expense = roomDb.expenseDao().getById(1)
            assertNotNull(expense)
            assertNull(expense!!.time)
            assertEquals(99.0, expense.amount, 0.001)

            // v1 DB had no blocked_apps table, so migration seeds defaults
            assertEquals(10, roomDb.blockedAppDao().getAll().size)
        } finally {
            roomDb.close()
        }
    }
}
