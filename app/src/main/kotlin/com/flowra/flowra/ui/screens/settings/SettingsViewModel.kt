package com.flowra.flowra.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowra.flowra.core.update.AppUpdateInfo
import com.flowra.flowra.core.update.AppUpdateManager
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.core.version.AppVersionInfo
import com.flowra.flowra.data.local.FlowraaDatabase
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.data.repository.ExpenseRepository
import com.flowra.flowra.data.repository.StudyLockRepository
import com.flowra.flowra.data.repository.TaskRepository
import com.flowra.flowra.domain.model.AppSettings
import com.flowra.flowra.domain.model.AppThemeMode
import com.flowra.flowra.domain.model.PermissionStatus
import com.flowra.flowra.domain.scheduler.TaskNotificationScheduler
import com.flowra.flowra.platform.export.ExportService
import com.flowra.flowra.ui.theme.AstryxThemePreset
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val permissions: PermissionStatus = PermissionStatus(),
    val versionLabel: String = "Version ${AppVersionInfo.versionName}",
    val availableUpdate: AppUpdateInfo? = null,
)

sealed interface SettingsEvent {
    data class ShowMessage(val message: String) : SettingsEvent
    data class LaunchCsvDocumentPicker(val suggestedFileName: String, val csvContent: String) : SettingsEvent
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsManager: SettingsManager,
    private val studyLockRepository: StudyLockRepository,
    private val taskRepository: TaskRepository,
    private val expenseRepository: ExpenseRepository,
    private val notificationScheduler: TaskNotificationScheduler,
    private val appUpdateManager: AppUpdateManager,
    private val database: FlowraaDatabase,
) : ViewModel() {

    private val _events = MutableStateFlow<SettingsEvent?>(null)
    val events: StateFlow<SettingsEvent?> = _events

    private var pendingCsvContent: String = ""
    private var pendingFileName: String = ""

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsManager.settingsFlow,
        studyLockRepository.permissions,
        appUpdateManager.availableUpdate,
    ) { settings, permissions, availableUpdate ->
        SettingsUiState(
            settings = settings,
            permissions = permissions,
            versionLabel = "Version ${AppVersionInfo.versionName}",
            availableUpdate = availableUpdate,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    fun checkForUpdates() {
        appUpdateManager.checkForUpdates(manual = true)
    }

    init {
        refreshPermissions()
    }

    fun consumeEvent() {
        _events.value = null
    }

    fun refreshPermissions() {
        studyLockRepository.checkPermissions()
    }

    fun onPermissionGrantedAndReschedule() {
        viewModelScope.launch {
            studyLockRepository.checkPermissions()
            rescheduleAlarmsInternal()
        }
    }

    fun openNotificationSettings() = studyLockRepository.openNotificationSettings()
    fun openExactAlarmSettings() = studyLockRepository.openExactAlarmSettings()

    fun setPreAlertEnabled(enabled: Boolean) {
        settingsManager.preAlertEnabled = enabled
        viewModelScope.launch { rescheduleAlarmsInternal() }
    }

    fun setPreAlertMinutes(minutes: Int) {
        settingsManager.preAlertMinutes = minutes
        viewModelScope.launch { rescheduleAlarmsInternal() }
    }

    fun setUserName(name: String) {
        settingsManager.userName = name
    }

    fun setUserRole(role: String) {
        settingsManager.userRole = role
    }

    fun setThemeMode(mode: AppThemeMode) {
        settingsManager.themeMode = mode
    }

    fun setAstryxPreset(preset: AstryxThemePreset) {
        settingsManager.astryxPresetKey = preset.key
    }

    fun setCurrency(code: String, symbol: String) {
        settingsManager.setCurrency(code, symbol)
    }

    fun setMonthlyBudget(amount: Double) {
        settingsManager.monthlyBudget = amount
    }

    fun prepareExpensesCsvExport() {
        viewModelScope.launch {
            val expenses = expenseRepository.getAllExpenses()
            if (expenses.isEmpty()) {
                _events.value = SettingsEvent.ShowMessage("No expenses to export")
                return@launch
            }
            val monthLabel = DateTimeHelper.formatMonth(LocalDate.now())
            val csv = ExportService.buildExpensesCsv(expenses)
            val fileName = ExportService.expensesFileName(monthLabel)
            pendingCsvContent = csv
            pendingFileName = fileName
            _events.value = SettingsEvent.LaunchCsvDocumentPicker(fileName, csv)
        }
    }

    fun onCsvDocumentUriSelected(context: Context, uri: Uri?) {
        val csv = pendingCsvContent
        val fileName = pendingFileName
        if (csv.isEmpty()) return

        viewModelScope.launch {
            if (uri != null) {
                val res = withContext(Dispatchers.IO) {
                    ExportService.writeCsvToUri(context, uri, csv)
                }
                res.onSuccess {
                    _events.value = SettingsEvent.ShowMessage("Exported to: $fileName")
                }.onFailure { err ->
                    _events.value = SettingsEvent.ShowMessage("Export failed: ${err.message}")
                }
            } else {
                // Save cleanly to Downloads/Flowraa if user backed out or fallback requested? No, wait:
                // SAF cancel shouldn't silently create duplicate files unless fallback desired. Do nothing on cancel.
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                database.clearAllAndReseedDefaults()
            }
            notificationScheduler.cancelAllNotifications()
            taskRepository.refreshDashboard()
            expenseRepository.refreshAll()
            studyLockRepository.loadBlockedApps()
            studyLockRepository.loadSessionHistory()
            _events.value = SettingsEvent.ShowMessage("All data cleared")
        }
    }

    private suspend fun rescheduleAlarmsInternal() {
        val futureTasks = taskRepository.getAllFutureActiveTasks()
        notificationScheduler.rescheduleAllNotifications(
            futureTasks = futureTasks,
            preAlertEnabled = settingsManager.preAlertEnabled,
            preAlertMinutes = settingsManager.preAlertMinutes,
        )
    }
}
