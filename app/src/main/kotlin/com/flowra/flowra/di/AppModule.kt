package com.flowra.flowra.di

import android.content.Context
import androidx.room.Room
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.data.local.FlowraaDatabase
import com.flowra.flowra.data.local.FlowraaDatabaseCallback
import com.flowra.flowra.data.local.FlowraaDatabaseMigrations
import com.flowra.flowra.data.local.LegacyDatabaseFileMigrator
import com.flowra.flowra.data.local.dao.BlockedAppDao
import com.flowra.flowra.data.local.dao.BudgetDao
import com.flowra.flowra.data.local.dao.ExpenseDao
import com.flowra.flowra.data.local.dao.SettingDao
import com.flowra.flowra.data.local.dao.StudyLockAttemptDao
import com.flowra.flowra.data.local.dao.StudyLockSessionDao
import com.flowra.flowra.data.local.dao.TaskDao
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.data.repository.ExpenseRepository
import com.flowra.flowra.data.repository.StudyLockRepository
import com.flowra.flowra.data.repository.TaskRepository
import com.flowra.flowra.domain.scheduler.TaskNotificationScheduler
import com.flowra.flowra.platform.notification.AndroidTaskNotificationScheduler
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideFlowraaDatabase(@ApplicationContext context: Context): FlowraaDatabase {
        LegacyDatabaseFileMigrator.migrateTimecashIfNeeded(context)
        return Room.databaseBuilder(
            context,
            FlowraaDatabase::class.java,
            AppConstants.DATABASE_NAME,
        )
            .addMigrations(*FlowraaDatabaseMigrations.ALL_MIGRATIONS)
            .addCallback(FlowraaDatabaseCallback)
            .build()
    }

    @Provides
    fun provideTaskDao(database: FlowraaDatabase): TaskDao = database.taskDao()

    @Provides
    fun provideExpenseDao(database: FlowraaDatabase): ExpenseDao = database.expenseDao()

    @Provides
    fun provideBudgetDao(database: FlowraaDatabase): BudgetDao = database.budgetDao()

    @Provides
    fun provideSettingDao(database: FlowraaDatabase): SettingDao = database.settingDao()

    @Provides
    fun provideBlockedAppDao(database: FlowraaDatabase): BlockedAppDao = database.blockedAppDao()

    @Provides
    fun provideStudyLockSessionDao(database: FlowraaDatabase): StudyLockSessionDao =
        database.studyLockSessionDao()

    @Provides
    fun provideStudyLockAttemptDao(database: FlowraaDatabase): StudyLockAttemptDao =
        database.studyLockAttemptDao()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SchedulerModule {
    @Binds
    @Singleton
    abstract fun bindTaskNotificationScheduler(
        impl: AndroidTaskNotificationScheduler,
    ): TaskNotificationScheduler
}

@EntryPoint
@InstallIn(SingletonComponent::class)
interface FlowraaEntryPoint {
    fun database(): FlowraaDatabase
    fun settingsManager(): SettingsManager
    fun taskRepository(): TaskRepository
    fun expenseRepository(): ExpenseRepository
    fun studyLockRepository(): StudyLockRepository
    fun notificationScheduler(): TaskNotificationScheduler
}
