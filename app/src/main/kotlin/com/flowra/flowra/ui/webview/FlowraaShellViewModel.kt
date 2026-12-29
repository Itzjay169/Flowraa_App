package com.flowra.flowra.ui.webview

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowra.flowra.StudyLockManager
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.core.update.AppUpdateInfo
import com.flowra.flowra.core.update.AppUpdateManager
import com.flowra.flowra.core.update.AppUpdateState
import com.flowra.flowra.core.util.CurrencyHelper
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.data.local.FlowraaDatabase
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.data.repository.ExpenseDashboardSnapshot
import com.flowra.flowra.data.repository.ExpenseRepository
import com.flowra.flowra.data.repository.StudyLockRepository
import com.flowra.flowra.data.repository.TaskDashboardSnapshot
import com.flowra.flowra.data.repository.TaskRepository
import com.flowra.flowra.domain.model.AppSettings
import com.flowra.flowra.domain.model.AppThemeMode
import com.flowra.flowra.domain.model.BlockedApp
import com.flowra.flowra.domain.model.InstalledAppInfo
import com.flowra.flowra.domain.model.PermissionStatus
import com.flowra.flowra.domain.model.StudyLockAttempt
import com.flowra.flowra.domain.model.StudyLockLiveState
import com.flowra.flowra.domain.model.StudyLockSession
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.domain.scheduler.TaskNotificationScheduler
import com.flowra.flowra.platform.export.ExportService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import kotlin.math.roundToInt

/**
 * Single Hilt coordinator connecting the unified React 19 WebView UI to all
 * existing Flowraa repositories, StudyLockManager, AlarmScheduler, and AppUpdateManager.
 */
@HiltViewModel
class FlowraaShellViewModel @Inject constructor(
    private val settingsManager: SettingsManager,
    private val taskRepository: TaskRepository,
    private val expenseRepository: ExpenseRepository,
    private val studyLockRepository: StudyLockRepository,
    private val notificationScheduler: TaskNotificationScheduler,
    private val appUpdateManager: AppUpdateManager,
    private val database: FlowraaDatabase,
) : ViewModel() {

    private val isLoading = MutableStateFlow(true)
    private val isRefreshing = MutableStateFlow(false)
    private val clockTick = MutableStateFlow(LocalDateTime.now())
    private val selectedTimetableDate = MutableStateFlow(LocalDate.now())
    private val timetableTasks = MutableStateFlow<List<Task>>(emptyList())
    private val weeklyCompletedCounts = MutableStateFlow(List(7) { 0 })
    private val prevMonthTotal = MutableStateFlow(0.0)
    private val installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    private val isLoadingInstalledApps = MutableStateFlow(false)
    private var includeInstalledApps = false
    private val sessionAttempts = MutableStateFlow<Map<Int, List<StudyLockAttempt>>>(emptyMap())
    private val liveRemainingOverride = MutableStateFlow<Long?>(null)

    private val _snapshotJson = MutableStateFlow<JSONObject?>(null)
    val snapshotJson: StateFlow<JSONObject?> = _snapshotJson.asStateFlow()

    private val _csvRequest = MutableStateFlow<Pair<String, String>?>(null)
    val csvRequest: StateFlow<Pair<String, String>?> = _csvRequest.asStateFlow()

    private val _toastEvent = MutableStateFlow<Pair<Long, String>?>(null)
    val toastEvent: StateFlow<Pair<Long, String>?> = _toastEvent.asStateFlow()

    private val _bridgeEvent = MutableStateFlow<Triple<Long, String, JSONObject>?>(null)
    val bridgeEvent: StateFlow<Triple<Long, String, JSONObject>?> = _bridgeEvent.asStateFlow()

    private var pendingCsvContent: String = ""
    private var pendingCsvName: String = ""
    private var lastUpdateInfo: AppUpdateInfo? = null
    private var lastUpdateFile: File? = null
    private var lockTickerJob: Job? = null
    private var wasLockActive: Boolean = false
    private var lastActiveTitle: String = "Study Session"
    private var lastActiveDurationMinutes: Int = 25
    private var lastActiveAttempts: Int = 0
    private var currentIsDark: Boolean = true
    private var currentShowIntro: Boolean = false
    private var savedUiStates: Map<String, String> = emptyMap()
    private var eventSeq: Long = 0L

    init {
        refreshAll(initial = true)
        observeSources()
        startPeriodicTickers()
        observeLiveStudyLock()
    }

    fun configureShellMeta(isDark: Boolean, showLogoIntro: Boolean, uiStates: Map<String, String>) {
        currentIsDark = isDark
        currentShowIntro = showLogoIntro
        savedUiStates = uiStates
        _snapshotJson.value?.let { existing ->
            val updated = JSONObject(existing.toString())
                .put("isDark", isDark)
                .put("showLogoIntro", showLogoIntro)
            _snapshotJson.value = updated
        }
    }

    fun consumeToast() {
        _toastEvent.value = null
    }

    fun consumeCsvRequest() {
        _csvRequest.value = null
    }

    fun consumeBridgeEvent() {
        _bridgeEvent.value = null
    }

    private fun emitToast(msg: String) {
        _toastEvent.value = (++eventSeq) to msg
    }

    private fun emitBridgeEvent(type: String, payload: JSONObject) {
        _bridgeEvent.value = Triple(++eventSeq, type, payload)
    }

    private fun observeSources() {
        viewModelScope.launch {
            val baseFlow = combine(
                isLoading,
                isRefreshing,
                settingsManager.settingsFlow,
                taskRepository.dashboard,
                expenseRepository.dashboard,
            ) { loading, refreshing, settings, taskDash, expDash ->
                BaseBundle(loading, refreshing, settings, taskDash, expDash)
            }

            val lockFlow = combine(
                studyLockRepository.permissions,
                studyLockRepository.liveState,
                studyLockRepository.blockedApps,
                studyLockRepository.sessionHistory,
                liveRemainingOverride,
            ) { perms, live, blocked, history, remOverride ->
                val effective = if (live.isActive && remOverride != null) {
                    live.copy(remainingSeconds = remOverride)
                } else {
                    live
                }
                LockBundle(perms, effective, blocked, history)
            }

            val extraFlow = combine(
                selectedTimetableDate,
                timetableTasks,
                weeklyCompletedCounts,
                prevMonthTotal,
                clockTick,
            ) { tDate, tTasks, wCounts, prevTotal, now ->
                ExtraBundle(tDate, tTasks, wCounts, prevTotal, now)
            }

            val metaFlow = combine(
                appUpdateManager.state,
                appUpdateManager.availableUpdate,
                installedApps,
                isLoadingInstalledApps,
                sessionAttempts,
            ) { uState, uAvail, instApps, instLoading, attempts ->
                MetaBundle(uState, uAvail, instApps, instLoading, attempts)
            }

            combine(baseFlow, lockFlow, extraFlow, metaFlow) { b, l, e, m ->
                buildFullSnapshot(b, l, e, m)
            }.collect { json ->
                _snapshotJson.value = json
            }
        }
    }

    private fun startPeriodicTickers() {
        viewModelScope.launch {
            while (isActive) {
                delay(30_000L)
                refreshSilent()
            }
        }
        viewModelScope.launch {
            while (isActive) {
                delay(5_000L)
                clockTick.value = LocalDateTime.now()
            }
        }
    }

    private fun observeLiveStudyLock() {
        viewModelScope.launch {
            studyLockRepository.liveState.collect { live ->
                if (live.isActive) {
                    wasLockActive = true
                    lastActiveTitle = live.taskTitle
                    lastActiveDurationMinutes = live.durationMinutes
                    lastActiveAttempts = live.blockedAttempts
                    startLockTickerIfNeeded()
                } else {
                    stopLockTicker()
                    if (wasLockActive) {
                        wasLockActive = false
                        if (System.currentTimeMillis() >= StudyLockManager.endTimeMillis - 1_000L) {
                            emitBridgeEvent(
                                "CELEBRATION",
                                JSONObject()
                                    .put("title", "Study Lock completed")
                                    .put("subtitle", "You stayed focused on \"$lastActiveTitle\".")
                                    .put("durationMinutes", lastActiveDurationMinutes)
                                    .put("blockedAttempts", lastActiveAttempts),
                            )
                        }
                        studyLockRepository.loadSessionHistory()
                    }
                }
            }
        }
    }

    private fun startLockTickerIfNeeded() {
        if (lockTickerJob?.isActive == true) return
        lockTickerJob = viewModelScope.launch {
            while (isActive && StudyLockManager.isLockActive) {
                val remaining = StudyLockManager.getRemainingSeconds()
                lastActiveAttempts = StudyLockManager.blockedAttemptsCount
                liveRemainingOverride.value = remaining
                if (remaining <= 0L) {
                    val title = StudyLockManager.currentTaskTitle
                    val duration = StudyLockManager.durationMinutes
                    val attempts = StudyLockManager.blockedAttemptsCount
                    wasLockActive = false
                    studyLockRepository.stopStudyLock(endedEarly = false, completed = true)
                    emitBridgeEvent(
                        "CELEBRATION",
                        JSONObject()
                            .put("title", "Study Lock completed")
                            .put("subtitle", "You stayed focused on \"$title\".")
                            .put("durationMinutes", duration)
                            .put("blockedAttempts", attempts),
                    )
                    break
                }
                delay(1_000L)
            }
        }
    }

    private fun stopLockTicker() {
        lockTickerJob?.cancel()
        lockTickerJob = null
        liveRemainingOverride.value = null
    }

    fun refreshAll(initial: Boolean = false) {
        viewModelScope.launch {
            if (initial) isLoading.value = true else isRefreshing.value = true
            runCatching {
                refreshCoreData()
            }
            isLoading.value = false
            isRefreshing.value = false
        }
    }

    fun refreshSilent() {
        viewModelScope.launch {
            runCatching { refreshCoreData() }
        }
    }

    private suspend fun refreshCoreData() {
        taskRepository.refreshDashboard()
        expenseRepository.refreshAll()
        studyLockRepository.checkPermissions()
        studyLockRepository.loadBlockedApps()
        studyLockRepository.loadSessionHistory()
        val dateStr = DateTimeHelper.formatDateForDb(selectedTimetableDate.value)
        timetableTasks.value = taskRepository.getTasksForDate(dateStr)
        val weekDays = DateTimeHelper.getDaysInWeek(LocalDate.now())
        weeklyCompletedCounts.value = weekDays.map { day ->
            taskRepository.getTasksForDate(DateTimeHelper.formatDateForDb(day)).count { it.isCompleted }
        }
        prevMonthTotal.value = expenseRepository.getPreviousMonthTotal()
        clockTick.value = LocalDateTime.now()
        if (StudyLockManager.isLockActive) {
            liveRemainingOverride.value = StudyLockManager.getRemainingSeconds()
            startLockTickerIfNeeded()
        }
    }

    fun onPermissionsChangedReschedule() {
        viewModelScope.launch {
            studyLockRepository.checkPermissions()
            rescheduleAlarmsInternal()
        }
    }

    fun completeOnboarding(payload: JSONObject) {
        val code = payload.optString("currencyCode", AppConstants.DEFAULT_CURRENCY_CODE)
        val symbol = AppConstants.currencies[code] ?: AppConstants.DEFAULT_CURRENCY
        val role = payload.optString("role", AppConstants.ROLE_STUDENT)
            .takeIf { it in AppConstants.userRoles } ?: AppConstants.ROLE_STUDENT
        val userName = payload.optString("userName", "").trim().ifEmpty { null }
        val budget = if (payload.has("monthlyBudget") && !payload.isNull("monthlyBudget")) {
            payload.optDouble("monthlyBudget", 0.0).takeIf { it > 0.0 }
        } else {
            null
        }
        settingsManager.updateOnboardingSetup(
            currencyCode = code,
            currencySymbol = symbol,
            monthlyBudget = budget,
            userName = userName,
            userRole = role,
        )
        refreshSilent()
    }

    fun loadTimetableDate(dateStr: String) {
        val parsed = runCatching { DateTimeHelper.parseDateFromDb(dateStr) }.getOrNull() ?: return
        selectedTimetableDate.value = parsed
        viewModelScope.launch {
            timetableTasks.value = taskRepository.getTasksForDate(DateTimeHelper.formatDateForDb(parsed))
        }
    }

    fun handleTaskAction(action: String, taskId: Int) {
        viewModelScope.launch {
            when (action) {
                "start" -> {
                    taskRepository.startTask(taskId)
                    emitToast("Task started")
                }
                "complete" -> {
                    taskRepository.completeTask(taskId)
                    notificationScheduler.cancelTaskNotification(taskId)
                    emitToast("Task completed")
                }
                "delete" -> {
                    notificationScheduler.cancelTaskNotification(taskId)
                    taskRepository.deleteTask(taskId)
                    emitToast("Task deleted")
                }
            }
            refreshCoreData()
        }
    }

    fun saveTask(payload: JSONObject) {
        val id = if (payload.has("id") && !payload.isNull("id")) {
            payload.optInt("id", -1).takeIf { it > 0 }
        } else {
            null
        }
        val title = payload.optString("title", "").trim()
        if (title.isEmpty()) {
            emitBridgeEvent("TASK_SAVE_ERROR", JSONObject().put("message", "Please enter a task title"))
            return
        }
        val dateStr = payload.optString("date", DateTimeHelper.formatDateForDb(LocalDate.now()))
        val startStr = payload.optString("startTime", "09:00")
        val endStr = payload.optString("endTime", "10:00")
        val parsedDate = runCatching { DateTimeHelper.parseDateFromDb(dateStr) }.getOrElse { LocalDate.now() }
        val startTime = parseLocalTimeSafe(startStr) ?: LocalTime.of(9, 0)
        val endTime = parseLocalTimeSafe(endStr) ?: LocalTime.of(10, 0)
        if (!LocalDateTime.of(parsedDate, endTime).isAfter(LocalDateTime.of(parsedDate, startTime))) {
            emitBridgeEvent("TASK_SAVE_ERROR", JSONObject().put("message", "End time must be after start time"))
            return
        }
        val subject = payload.optString("subject", AppConstants.taskSubjects.first())
        val repeatType = payload.optString("repeatType", "Once")
            .takeIf { it in AppConstants.repeatTypes } ?: "Once"
        val repeatDays = payload.optString("repeatDays", "").ifBlank { null }
        val priority = payload.optString("priority", "Normal")
            .takeIf { it in AppConstants.taskPriorities } ?: "Normal"
        val notificationType = payload.optString("notificationType", "Sound + vibration")
            .takeIf { it in AppConstants.notificationTypes } ?: "Sound + vibration"
        val enableStudyLock = payload.optBoolean("enableStudyLock", false) &&
            subject in AppConstants.studyLockSubjects
        val notes = payload.optString("notes", "").trim().ifEmpty { null }
        val forceOverlap = payload.optBoolean("forceOverlap", false)

        viewModelScope.launch {
            val existing = id?.let { taskRepository.getTaskById(it) }
            val nowIso = LocalDateTime.now().toString()
            val candidate = Task(
                id = id,
                title = title,
                subject = subject,
                startTime = DateTimeHelper.formatTimeForDb(startTime),
                endTime = DateTimeHelper.formatTimeForDb(endTime),
                date = DateTimeHelper.formatDateForDb(parsedDate),
                repeatType = repeatType,
                repeatDays = if (repeatType == "Custom") repeatDays else null,
                priority = priority,
                notificationType = notificationType,
                notes = notes,
                status = existing?.status ?: AppConstants.STATUS_UPCOMING,
                createdAt = existing?.createdAt ?: nowIso,
                updatedAt = nowIso,
                enableStudyLock = enableStudyLock,
            )

            if (!forceOverlap) {
                val overlaps = taskRepository.checkOverlaps(candidate)
                if (overlaps.isNotEmpty()) {
                    val arr = JSONArray()
                    overlaps.forEach { o ->
                        arr.put(JSONObject().put("title", o.title).put("time", "${o.startTime} - ${o.endTime}"))
                    }
                    emitBridgeEvent("TASK_OVERLAP", JSONObject().put("conflicts", arr))
                    return@launch
                }
            }

            if (id != null) {
                taskRepository.updateTask(candidate)
                notificationScheduler.cancelTaskNotification(id)
                if (candidate.isUpcoming || candidate.isRunning) {
                    notificationScheduler.scheduleTaskNotification(candidate)
                    if (settingsManager.preAlertEnabled) {
                        notificationScheduler.schedulePreAlert(candidate, settingsManager.preAlertMinutes)
                    }
                }
                emitBridgeEvent("TASK_SAVED", JSONObject().put("message", "Task updated"))
            } else {
                val savedTask = taskRepository.insertTask(candidate)
                notificationScheduler.scheduleTaskNotification(savedTask)
                if (settingsManager.preAlertEnabled) {
                    notificationScheduler.schedulePreAlert(savedTask, settingsManager.preAlertMinutes)
                }
                if (candidate.repeatType != "Once") {
                    val recurring = taskRepository.generateAndInsertRecurringInstances(savedTask, 30, nowIso)
                    recurring.forEach { instance ->
                        notificationScheduler.scheduleTaskNotification(instance)
                        if (settingsManager.preAlertEnabled) {
                            notificationScheduler.schedulePreAlert(instance, settingsManager.preAlertMinutes)
                        }
                    }
                }
                emitBridgeEvent("TASK_SAVED", JSONObject().put("message", "Task added"))
            }
            selectedTimetableDate.value = parsedDate
            refreshCoreData()
        }
    }

    fun saveExpense(payload: JSONObject) {
        val id = if (payload.has("id") && !payload.isNull("id")) {
            payload.optInt("id", -1).takeIf { it > 0 }
        } else {
            null
        }
        val amount = payload.optDouble("amount", 0.0)
        if (amount <= 0.0) {
            emitBridgeEvent("EXPENSE_SAVE_ERROR", JSONObject().put("message", "Enter a valid amount"))
            return
        }
        val category = payload.optString("category", AppConstants.expenseCategories.first())
            .takeIf { it in AppConstants.expenseCategories } ?: "Other"
        val paymentMethod = payload.optString("paymentMethod", AppConstants.paymentMethods.first())
            .takeIf { it in AppConstants.paymentMethods } ?: "Other"
        val dateStr = payload.optString("date", DateTimeHelper.formatDateForDb(LocalDate.now()))
        val timeStr = payload.optString("time", DateTimeHelper.formatTimeForDb(LocalTime.now()))
        val note = payload.optString("note", "").trim().ifEmpty { null }

        viewModelScope.launch {
            val existing = id?.let { expenseRepository.getExpenseById(it) }
            val nowIso = LocalDateTime.now().toString()
            val expense = com.flowra.flowra.domain.model.Expense(
                id = id,
                amount = amount,
                category = category,
                note = note,
                paymentMethod = paymentMethod,
                date = dateStr,
                time = timeStr,
                createdAt = existing?.createdAt ?: nowIso,
                updatedAt = nowIso,
            )
            if (id != null) {
                expenseRepository.updateExpense(expense)
                emitBridgeEvent("EXPENSE_SAVED", JSONObject().put("message", "Expense updated"))
            } else {
                val alerts = expenseRepository.addExpense(expense, settingsManager.monthlyBudget)
                alerts.forEach { trigger ->
                    notificationScheduler.showBudgetWarning(
                        category = trigger.category,
                        spent = trigger.spent,
                        limit = trigger.limit,
                        symbol = settingsManager.currencySymbol,
                    )
                }
                emitBridgeEvent("EXPENSE_SAVED", JSONObject().put("message", "Expense added"))
            }
            refreshCoreData()
        }
    }

    fun deleteExpense(expenseId: Int) {
        viewModelScope.launch {
            expenseRepository.deleteExpense(expenseId)
            emitToast("Expense deleted")
            refreshCoreData()
        }
    }

    fun completeFocusSession(taskId: Int?, durationMinutes: Int) {
        viewModelScope.launch {
            val linked = taskId?.takeIf { it > 0 }?.let { taskRepository.getTaskById(it) }
            if (linked?.id != null) {
                taskRepository.completeTask(linked.id)
                notificationScheduler.cancelTaskNotification(linked.id)
                refreshCoreData()
            }
            val subtitle = if (linked != null) {
                "Finished focus session for \"${linked.title}\"."
            } else {
                "You completed your $durationMinutes minute focus session."
            }
            emitBridgeEvent(
                "CELEBRATION",
                JSONObject()
                    .put("title", "Focus session completed")
                    .put("subtitle", subtitle)
                    .put("durationMinutes", durationMinutes)
                    .put("blockedAttempts", JSONObject.NULL),
            )
        }
    }

    fun setStudyLockMasterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsManager.studyLockMasterEnabled = enabled
            if (!enabled && StudyLockManager.isLockActive) {
                wasLockActive = false
                studyLockRepository.stopStudyLock(endedEarly = true, completed = false)
            }
            emitToast(if (enabled) "Study Lock enabled" else "Study Lock paused")
        }
    }

    fun startStudyLock(title: String, durationMinutes: Int) {
        val cleanTitle = title.trim().ifEmpty { "Study Session" }
        viewModelScope.launch {
            if (!settingsManager.studyLockMasterEnabled) {
                emitToast("Turn on Study Lock Shield first")
                return@launch
            }
            val perms = studyLockRepository.checkPermissions()
            studyLockRepository.startStudyLock(
                taskId = null,
                taskTitle = cleanTitle,
                durationMinutes = durationMinutes,
            )
            liveRemainingOverride.value = durationMinutes * 60L
            startLockTickerIfNeeded()
            if (perms.usageAccess && perms.overlay) {
                emitToast("Study Lock blocking active for ${durationMinutes}m")
            } else {
                emitToast("Timer started — enable permissions to block apps")
            }
        }
    }

    fun endStudyLockEarly() {
        viewModelScope.launch {
            wasLockActive = false
            stopLockTicker()
            studyLockRepository.stopStudyLock(endedEarly = true, completed = false)
            emitToast("Study Lock ended")
        }
    }

    fun toggleBlockedApp(id: Int, isBlocked: Boolean) {
        viewModelScope.launch {
            studyLockRepository.toggleAppBlocked(id, isBlocked)
        }
    }

    fun addBlockedApp(packageName: String, appName: String) {
        viewModelScope.launch {
            studyLockRepository.addBlockedApp(packageName, appName)
            emitToast("$appName added to Study Lock")
        }
    }

    fun removeBlockedApp(id: Int) {
        viewModelScope.launch {
            studyLockRepository.removeBlockedApp(id)
            emitToast("Removed from Study Lock")
        }
    }

    fun resetDefaultBlockedApps() {
        viewModelScope.launch {
            studyLockRepository.resetDefaultBlockedApps()
            emitToast("Default apps restored")
        }
    }

    fun loadInstalledApps() {
        includeInstalledApps = true
        if (isLoadingInstalledApps.value) return
        if (installedApps.value.isNotEmpty()) {
            refreshSilent()
            return
        }
        viewModelScope.launch {
            isLoadingInstalledApps.value = true
            val apps = runCatching { studyLockRepository.getInstalledLaunchableApps() }
                .getOrElse { emptyList() }
            installedApps.value = apps
            isLoadingInstalledApps.value = false
        }
    }

    fun loadSessionAttempts(sessionId: Int) {
        viewModelScope.launch {
            val attempts = runCatching { studyLockRepository.getAttemptsForSession(sessionId) }
                .getOrElse { emptyList() }
            sessionAttempts.value = sessionAttempts.value + (sessionId to attempts)
        }
    }

    fun updateSetting(payload: JSONObject) {
        val key = payload.optString("key", "")
        when (key) {
            "userName" -> settingsManager.userName = payload.optString("value", "").trim()
            "userRole" -> {
                val role = payload.optString("value", "")
                if (role in AppConstants.userRoles) settingsManager.userRole = role
            }
            "themeMode" -> {
                val mode = AppThemeMode.fromKey(payload.optString("value", "system"))
                settingsManager.themeMode = mode
            }
            "preset" -> {
                val p = payload.optString("value", "indigo")
                if (p in setOf("indigo", "neutral", "matcha", "stone", "butter")) {
                    settingsManager.astryxPresetKey = p
                }
            }
            "currency" -> {
                val code = payload.optString("value", "INR")
                val symbol = AppConstants.currencies[code] ?: return
                settingsManager.setCurrency(code, symbol)
            }
            "monthlyBudget" -> {
                val amount = payload.optDouble("value", 0.0).coerceAtLeast(0.0)
                settingsManager.monthlyBudget = amount
            }
            "preAlertEnabled" -> {
                settingsManager.preAlertEnabled = payload.optBoolean("value", false)
                viewModelScope.launch { rescheduleAlarmsInternal() }
            }
            "preAlertMinutes" -> {
                val mins = payload.optInt("value", 5).coerceIn(1, 60)
                settingsManager.preAlertMinutes = mins
                viewModelScope.launch { rescheduleAlarmsInternal() }
            }
        }
    }

    fun prepareCsvExport() {
        viewModelScope.launch {
            val expenses = expenseRepository.getAllExpenses()
            if (expenses.isEmpty()) {
                emitToast("No expenses to export")
                return@launch
            }
            val monthLabel = DateTimeHelper.formatMonth(LocalDate.now())
            val csv = ExportService.buildExpensesCsv(expenses)
            val fileName = ExportService.expensesFileName(monthLabel)
            pendingCsvContent = csv
            pendingCsvName = fileName
            _csvRequest.value = fileName to csv
        }
    }

    fun onCsvUriSelected(context: Context, uri: Uri?) {
        val csv = pendingCsvContent
        val fileName = pendingCsvName
        if (csv.isEmpty() || uri == null) return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { ExportService.writeCsvToUri(context, uri, csv) }
            res.onSuccess { emitToast("Exported $fileName") }
                .onFailure { emitToast("Export failed: ${it.message}") }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { database.clearAllAndReseedDefaults() }
            notificationScheduler.cancelAllNotifications()
            refreshCoreData()
            emitToast("All data cleared")
        }
    }

    fun checkForUpdates() = appUpdateManager.checkForUpdates(manual = true)
    fun downloadUpdate() { lastUpdateInfo?.let { appUpdateManager.downloadAndInstall(it) } }
    fun installUpdate() {
        val info = lastUpdateInfo ?: return
        val file = lastUpdateFile ?: return
        appUpdateManager.installDownloaded(info, file)
    }
    fun cancelUpdateDownload() = appUpdateManager.cancelDownload()
    fun dismissUpdateDialog() = appUpdateManager.dismiss()
    fun openUpdateBrowser(fallbackUrl: String?) {
        val url = fallbackUrl ?: lastUpdateInfo?.downloadUrl ?: AppUpdateManager.RELEASES_PAGE_URL
        appUpdateManager.openDownloadInBrowser(url)
    }

    fun openSystemSettings(target: String) {
        when (target) {
            "notification" -> studyLockRepository.openNotificationSettings()
            "exactAlarm" -> studyLockRepository.openExactAlarmSettings()
            "usageAccess" -> studyLockRepository.openUsageAccessSettings()
            "overlay" -> studyLockRepository.openOverlayPermissionSettings()
            "batteryOptimization" -> studyLockRepository.openBatteryOptimizationSettings()
            "appInfo" -> studyLockRepository.openAppInfoSettings()
        }
    }

    private suspend fun rescheduleAlarmsInternal() {
        val upcoming = taskRepository.getAllFutureActiveTasks()
        notificationScheduler.rescheduleAllNotifications(
            futureTasks = upcoming,
            preAlertEnabled = settingsManager.preAlertEnabled,
            preAlertMinutes = settingsManager.preAlertMinutes,
        )
    }

    private fun parseLocalTimeSafe(raw: String): LocalTime? = runCatching {
        val parts = raw.split(":")
        LocalTime.of(parts[0].toInt(), parts[1].toInt())
    }.getOrNull()

    private fun buildFullSnapshot(
        b: BaseBundle,
        l: LockBundle,
        e: ExtraBundle,
        m: MetaBundle,
    ): JSONObject {
        val settings = b.settings
        val dash = b.taskDash
        val exp = b.expDash
        val symbol = settings.currencySymbol
        val isDark = currentIsDark

        val nextTaskObj = dash.nextTask?.let { taskToJson(it, e.now) } ?: JSONObject.NULL

        val todayTasksArr = JSONArray()
        dash.todayTasks.forEach { todayTasksArr.put(taskToJson(it, e.now)) }

        val timetableArr = JSONArray()
        e.timetableTasks.forEach { timetableArr.put(taskToJson(it, e.now)) }

        val allTasksArr = JSONArray()
        dash.todayTasks.forEach { allTasksArr.put(taskToJson(it, e.now)) }

        val expensesArr = JSONArray()
        exp.allExpenses.ifEmpty { exp.monthExpenses }.forEach { ex ->
            expensesArr.put(
                JSONObject()
                    .put("id", ex.id ?: -1)
                    .put("amount", ex.amount)
                    .put("amountFormatted", CurrencyHelper.format(ex.amount, symbol))
                    .put("category", ex.category)
                    .put("note", ex.note ?: "")
                    .put("paymentMethod", ex.paymentMethod ?: "Other")
                    .put("date", ex.date)
                    .put("time", ex.time ?: "")
                    .put("createdAt", ex.createdAt),
            )
        }

        val catTotalsObj = JSONObject()
        exp.categoryTotals.forEach { (k, v) -> catTotalsObj.put(k, v) }

        val trendArr = JSONArray()
        exp.dailyTrend.forEach { t ->
            trendArr.put(JSONObject().put("date", t.date).put("total", t.total))
        }

        val blockedArr = JSONArray()
        l.blockedApps.forEach { app ->
            blockedArr.put(
                JSONObject()
                    .put("id", app.id ?: -1)
                    .put("packageName", app.packageName)
                    .put("appName", app.appName)
                    .put("isBlocked", app.isBlocked)
                    .put("category", app.category ?: "Other")
                    .put("icon", studyLockRepository.getAppIconDataUri(app.packageName) ?: JSONObject.NULL),
            )
        }

        val installedArr = JSONArray()
        if (includeInstalledApps) {
            m.installedApps.forEach { app ->
                installedArr.put(
                    JSONObject()
                        .put("packageName", app.packageName)
                        .put("appName", app.appName)
                        .put("isSystemApp", app.isSystemApp)
                        .put("icon", studyLockRepository.getAppIconDataUri(app.packageName) ?: JSONObject.NULL),
                )
            }
        }

        val historyArr = JSONArray()
        l.history.forEach { s ->
            val attemptsArr = JSONArray()
            m.sessionAttempts[s.id]?.forEach { a ->
                attemptsArr.put(
                    JSONObject()
                        .put("id", a.id ?: -1)
                        .put("packageName", a.packageName)
                        .put("appName", a.appName ?: a.packageName)
                        .put("timestamp", DateTimeHelper.formatSessionTimestamp(a.timestamp))
                        .put("icon", studyLockRepository.getAppIconDataUri(a.packageName) ?: JSONObject.NULL),
                )
            }
            historyArr.put(
                JSONObject()
                    .put("id", s.id ?: -1)
                    .put("taskTitle", s.taskTitle)
                    .put("startTime", DateTimeHelper.formatSessionTimestamp(s.startTime))
                    .put("plannedMinutes", s.plannedDurationMinutes)
                    .put("actualMinutes", s.actualDurationMinutes)
                    .put("status", s.status)
                    .put("blockedAttemptsCount", s.blockedAttemptsCount)
                    .put("attemptsLoaded", m.sessionAttempts.containsKey(s.id))
                    .put("attempts", attemptsArr),
            )
        }

        val weekLabels = JSONArray()
        val weekCounts = JSONArray()
        val weekDays = DateTimeHelper.getDaysInWeek(LocalDate.now())
        weekDays.forEachIndexed { idx, day ->
            weekLabels.put(DateTimeHelper.formatDayOfWeekShort(day))
            weekCounts.put(e.weeklyCounts.getOrElse(idx) { 0 })
        }

        val plannedMonth = dash.monthTotal
        val completedMonth = dash.monthCompleted
        val missedMonth = dash.monthStats[AppConstants.STATUS_MISSED] ?: 0
        val monthRate = if (plannedMonth > 0) ((completedMonth.toDouble() / plannedMonth) * 100.0).roundToInt() else 0
        val hasBudget = settings.monthlyBudget > 0.0
        val budgetRemaining = settings.monthlyBudget - exp.monthTotal
        val spendingInsight = run {
            val topCat = exp.topCategory
            if (exp.categoryTotals.isEmpty() || exp.monthTotal <= 0.0) "" else {
                val topAmt = exp.categoryTotals[topCat] ?: 0.0
                val pct = ((topAmt / exp.monthTotal) * 100.0).roundToInt()
                "You spent ${CurrencyHelper.format(topAmt, symbol)} on $topCat this month ($pct% of total)."
            }
        }
        val momDiff = exp.monthTotal - e.prevMonthTotal
        val momPct = if (e.prevMonthTotal > 0.0) kotlin.math.abs((momDiff / e.prevMonthTotal) * 100.0).roundToInt() else 0

        val updateStateObj = serializeUpdateState(m.updateState)
        val availUpdate = m.availableUpdate?.let {
            JSONObject()
                .put("version", it.version)
                .put("sizeMbLabel", it.sizeMbLabel)
                .put("apkFileName", it.apkFileName)
                .put("publishedDate", it.publishedDate)
        } ?: JSONObject.NULL

        val uiStatesObj = JSONObject()
        savedUiStates.forEach { (k, v) -> uiStatesObj.put(k, v) }

        val roleSubjectsArr = JSONArray()
        AppConstants.getTaskSubjectsForRole(settings.userRole).forEach { roleSubjectsArr.put(it) }

        val studyLockSubjectsArr = JSONArray()
        AppConstants.studyLockSubjects.forEach { studyLockSubjectsArr.put(it) }

        val expenseCatsArr = JSONArray()
        AppConstants.expenseCategories.forEach { expenseCatsArr.put(it) }

        val payMethodsArr = JSONArray()
        AppConstants.paymentMethods.forEach { payMethodsArr.put(it) }

        val currenciesArr = JSONArray()
        AppConstants.currencies.forEach { (code, sym) ->
            currenciesArr.put(JSONObject().put("code", code).put("symbol", sym))
        }

        val greetingRaw = DateTimeHelper.getGreeting(settings.userName, e.now)
            .replace("\uD83D\uDC4B", "")
            .trim()

        return JSONObject()
            .put("isLoading", b.isLoading)
            .put("isRefreshing", b.isRefreshing)
            .put("isOnboardingComplete", settings.isOnboardingComplete)
            .put("showLogoIntro", currentShowIntro)
            .put("hour", e.now.hour)
            .put("todayDate", DateTimeHelper.formatDateForDb(LocalDate.now()))
            .put("dateLabel", DateTimeHelper.formatDate(e.now))
            .put("greeting", greetingRaw)
            .put("userName", settings.userName)
            .put("userRole", settings.userRole)
            .put("preset", settings.astryxPresetKey)
            .put(
                "themeMode",
                when (settings.themeMode) {
                    AppThemeMode.LIGHT -> "light"
                    AppThemeMode.DARK -> "dark"
                    AppThemeMode.SYSTEM -> "system"
                },
            )
            .put("isDark", isDark)
            .put("currencySymbol", symbol)
            .put("currencyCode", settings.currencyCode)
            .put("monthlyBudget", settings.monthlyBudget)
            .put("preAlertEnabled", settings.preAlertEnabled)
            .put("preAlertMinutes", settings.preAlertMinutes)
            .put("uiStates", uiStatesObj)
            .put("availableUpdate", availUpdate)
            .put("updateState", updateStateObj)
            .put(
                "permissions",
                JSONObject()
                    .put("notification", l.permissions.notification)
                    .put("exactAlarm", l.permissions.exactAlarm)
                    .put("usageAccess", l.permissions.usageAccess)
                    .put("overlay", l.permissions.overlay)
                    .put("batteryOptimization", l.permissions.batteryOptimization)
                    .put("restrictedLikely", studyLockRepository.isRestrictedSettingsLikely()),
            )
            .put(
                "streak",
                JSONObject()
                    .put("currentStreak", dash.streakStats.currentStreak)
                    .put("bestStreak", dash.streakStats.bestStreak)
                    .put("totalStudyHours", dash.streakStats.totalStudyHours),
            )
            .put(
                "studyLock",
                JSONObject()
                    .put("masterEnabled", settings.studyLockMasterEnabled)
                    .put("blockedAppsCount", l.blockedApps.count { it.isBlocked })
                    .put("isActive", l.liveState.isActive)
                    .put("isPaused", l.liveState.isPaused)
                    .put("taskTitle", l.liveState.taskTitle)
                    .put("remainingSeconds", l.liveState.remainingSeconds.coerceAtLeast(0L))
                    .put("blockedAttempts", l.liveState.blockedAttempts)
                    .put("durationMinutes", l.liveState.durationMinutes)
                    .put("blockedApps", blockedArr)
                    .put("history", historyArr)
                    .put("installedApps", installedArr)
                    .put("isLoadingInstalledApps", m.isLoadingInstalledApps),
            )
            .put("nextTask", nextTaskObj)
            .put(
                "todayStats",
                JSONObject()
                    .put("completed", dash.todayCompleted)
                    .put("total", dash.todayTotal)
                    .put("missed", dash.todayMissed)
                    .put("completionRate", dash.todayCompletionRate),
            )
            .put(
                "expenseStats",
                JSONObject()
                    .put("todayTotal", exp.todayTotal)
                    .put("monthTotal", exp.monthTotal)
                    .put("todayFormatted", CurrencyHelper.formatCompact(exp.todayTotal, symbol))
                    .put("monthFormatted", CurrencyHelper.formatCompact(exp.monthTotal, symbol))
                    .put("topCategory", exp.topCategory)
                    .put("dailyAverage", exp.dailyAverage())
                    .put("dailyAverageFormatted", CurrencyHelper.format(exp.dailyAverage(), symbol))
                    .put("mostExpensiveDay", exp.getMostExpensiveDay())
                    .put("categoryTotals", catTotalsObj)
                    .put("dailyTrend", trendArr),
            )
            .put("todayTasks", todayTasksArr)
            .put(
                "timetable",
                JSONObject()
                    .put("selectedDate", DateTimeHelper.formatDateForDb(e.timetableDate))
                    .put("selectedDateLabel", DateTimeHelper.formatDate(e.timetableDate))
                    .put("tasks", timetableArr),
            )
            .put("expenses", expensesArr)
            .put(
                "reports",
                JSONObject()
                    .put("plannedMonth", plannedMonth)
                    .put("completedMonth", completedMonth)
                    .put("missedMonth", missedMonth)
                    .put("monthCompletionRatePercent", monthRate)
                    .put("hasBudget", hasBudget)
                    .put("budgetRemaining", budgetRemaining)
                    .put("budgetRemainingFormatted", CurrencyHelper.format(kotlin.math.abs(budgetRemaining), symbol))
                    .put("overBudget", budgetRemaining < 0.0)
                    .put("spendingInsight", spendingInsight)
                    .put("prevMonthTotal", e.prevMonthTotal)
                    .put("monthOverMonthDiff", momDiff)
                    .put("monthOverMonthPercent", momPct)
                    .put("weekLabels", weekLabels)
                    .put("weekCounts", weekCounts),
            )
            .put(
                "constants",
                JSONObject()
                    .put("appName", AppConstants.APP_NAME)
                    .put("developerName", AppConstants.DEVELOPER_NAME)
                    .put("leadDeveloper", AppConstants.LEAD_DEVELOPER_NAME)
                    .put("tagline", AppConstants.COMPANY_TAGLINE)
                    .put("companyAbout", AppConstants.COMPANY_ABOUT)
                    .put("aboutFlowraa", AppConstants.ABOUT_FLOWRAA_DESCRIPTION)
                    .put("copyright", AppConstants.COPYRIGHT_CLAIM)
                    .put("githubRepoUrl", AppConstants.GITHUB_REPO_URL)
                    .put("githubProfileUrl", AppConstants.GITHUB_PROFILE_URL)
                    .put("instagramUrl", AppConstants.INSTAGRAM_URL)
                    .put("privacyPolicyUrl", AppConstants.PRIVACY_POLICY_URL)
                    .put("upiId", AppConstants.DONATION_UPI_ID)
                    .put("roleSubjects", roleSubjectsArr)
                    .put("studyLockSubjects", studyLockSubjectsArr)
                    .put("expenseCategories", expenseCatsArr)
                    .put("paymentMethods", payMethodsArr)
                    .put("currencies", currenciesArr)
                    .put("donationEnabled", AppConstants.IS_DONATION_ENABLED),
            )
    }

    private fun taskToJson(task: Task, now: LocalDateTime): JSONObject = JSONObject()
        .put("id", task.id ?: -1)
        .put("title", task.title)
        .put("subject", task.subject ?: JSONObject.NULL)
        .put("startTime", task.startTime)
        .put("endTime", task.endTime)
        .put("date", task.date)
        .put("repeatType", task.repeatType)
        .put("repeatDays", task.repeatDays ?: "")
        .put("priority", task.priority)
        .put("notificationType", task.notificationType)
        .put("notes", task.notes ?: "")
        .put("status", task.status)
        .put("enableStudyLock", task.enableStudyLock)
        .put("durationMinutes", task.durationMinutes)
        .put("countdown", runCatching { DateTimeHelper.getCountdown(task.startDateTime, now) }.getOrDefault(""))
        .put("isUpcoming", task.isUpcoming)
        .put("isRunning", task.isRunning)
        .put("isCompleted", task.isCompleted)
        .put("isMissed", task.isMissed)
        .put("isSkipped", task.isSkipped)

    private fun serializeUpdateState(state: AppUpdateState): JSONObject = when (state) {
        AppUpdateState.Idle -> JSONObject().put("kind", "idle")
        AppUpdateState.Checking -> JSONObject().put("kind", "checking")
        is AppUpdateState.UpToDate -> JSONObject()
            .put("kind", "upToDate")
            .put("currentVersion", state.currentVersion)
        is AppUpdateState.Available -> {
            lastUpdateInfo = state.info
            JSONObject()
                .put("kind", "available")
                .put("version", state.info.version)
                .put("apkFileName", state.info.apkFileName)
                .put("sizeMbLabel", state.info.sizeMbLabel)
                .put("publishedDate", state.info.publishedDate)
                .put("hasSha256", state.info.sha256.length == 64)
                .put("downloadUrl", state.info.downloadUrl)
        }
        is AppUpdateState.Downloading -> {
            lastUpdateInfo = state.info
            JSONObject()
                .put("kind", "downloading")
                .put("version", state.info.version)
                .put("progress", state.progress)
                .put("downloadedMb", String.format(java.util.Locale.US, "%.1f", state.downloadedBytes / (1024.0 * 1024.0)))
                .put("totalMb", String.format(java.util.Locale.US, "%.1f", state.totalBytes / (1024.0 * 1024.0)))
        }
        is AppUpdateState.NeedsInstallPermission -> {
            lastUpdateInfo = state.info
            lastUpdateFile = state.apkFile
            JSONObject()
                .put("kind", "needsInstallPermission")
                .put("version", state.info.version)
        }
        is AppUpdateState.ReadyToInstall -> {
            lastUpdateInfo = state.info
            lastUpdateFile = state.apkFile
            JSONObject()
                .put("kind", "readyToInstall")
                .put("version", state.info.version)
        }
        is AppUpdateState.Error -> JSONObject()
            .put("kind", "error")
            .put("message", state.message)
            .put("fallbackUrl", state.fallbackUrl ?: JSONObject.NULL)
    }

    override fun onCleared() {
        lockTickerJob?.cancel()
        super.onCleared()
    }

    private data class BaseBundle(
        val isLoading: Boolean,
        val isRefreshing: Boolean,
        val settings: AppSettings,
        val taskDash: TaskDashboardSnapshot,
        val expDash: ExpenseDashboardSnapshot,
    )

    private data class LockBundle(
        val permissions: PermissionStatus,
        val liveState: StudyLockLiveState,
        val blockedApps: List<BlockedApp>,
        val history: List<StudyLockSession>,
    )

    private data class ExtraBundle(
        val timetableDate: LocalDate,
        val timetableTasks: List<Task>,
        val weeklyCounts: List<Int>,
        val prevMonthTotal: Double,
        val now: LocalDateTime,
    )

    private data class MetaBundle(
        val updateState: AppUpdateState,
        val availableUpdate: AppUpdateInfo?,
        val installedApps: List<InstalledAppInfo>,
        val isLoadingInstalledApps: Boolean,
        val sessionAttempts: Map<Int, List<StudyLockAttempt>>,
    )
}
