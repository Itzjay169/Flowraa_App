package com.flowra.flowra.ui.screens.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowra.flowra.core.util.CurrencyHelper
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.data.repository.ExpenseDashboardSnapshot
import com.flowra.flowra.data.repository.ExpenseRepository
import com.flowra.flowra.data.repository.TaskDashboardSnapshot
import com.flowra.flowra.data.repository.TaskRepository
import com.flowra.flowra.domain.model.AppSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt

data class ReportsUiState(
    val taskSnapshot: TaskDashboardSnapshot = TaskDashboardSnapshot(),
    val expenseSnapshot: ExpenseDashboardSnapshot = ExpenseDashboardSnapshot(),
    val settings: AppSettings = AppSettings(),
    val weeklyCompletedCounts: List<Int> = List(7) { 0 },
    val prevMonthTotal: Double = 0.0,
    val isRefreshing: Boolean = false,
) {
    val plannedMonth: Int get() = taskSnapshot.monthTotal
    val completedMonth: Int get() = taskSnapshot.monthCompleted
    val missedMonth: Int get() = taskSnapshot.monthStats["Missed"] ?: 0
    val monthCompletionRatePercent: Int
        get() = if (plannedMonth > 0) ((completedMonth.toDouble() / plannedMonth) * 100.0).roundToInt() else 0

    val currencySymbol: String get() = settings.currencySymbol
    val hasBudget: Boolean get() = settings.monthlyBudget > 0.0
    val budgetRemaining: Double get() = settings.monthlyBudget - expenseSnapshot.monthTotal
    val dailyAverage: Double get() = expenseSnapshot.dailyAverage()

    val spendingInsight: String
        get() {
            val total = expenseSnapshot.monthTotal
            val topCat = expenseSnapshot.topCategory
            if (expenseSnapshot.categoryTotals.isEmpty() || total <= 0.0) return ""
            val topAmount = expenseSnapshot.categoryTotals[topCat] ?: 0.0
            val pct = ((topAmount / total) * 100.0).roundToInt()
            return "You spent ${CurrencyHelper.format(topAmount, currencySymbol)} on $topCat this month, which is $pct% of your total expenses."
        }

    val monthOverMonthDiff: Double get() = expenseSnapshot.monthTotal - prevMonthTotal
    val monthOverMonthPercent: Int
        get() = if (prevMonthTotal > 0.0) {
            kotlin.math.abs(((monthOverMonthDiff / prevMonthTotal) * 100.0)).roundToInt()
        } else {
            0
        }
}

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val expenseRepository: ExpenseRepository,
    settingsManager: SettingsManager,
) : ViewModel() {

    private val weeklyCounts = MutableStateFlow(List(7) { 0 })
    private val prevMonthTotal = MutableStateFlow(0.0)
    private val isRefreshing = MutableStateFlow(false)

    val uiState: StateFlow<ReportsUiState> = combine(
        taskRepository.dashboard,
        expenseRepository.dashboard,
        settingsManager.settingsFlow,
        weeklyCounts,
        prevMonthTotal,
        isRefreshing,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        ReportsUiState(
            taskSnapshot = values[0] as TaskDashboardSnapshot,
            expenseSnapshot = values[1] as ExpenseDashboardSnapshot,
            settings = values[2] as AppSettings,
            weeklyCompletedCounts = values[3] as List<Int>,
            prevMonthTotal = values[4] as Double,
            isRefreshing = values[5] as Boolean,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReportsUiState(),
    )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            isRefreshing.value = true
            runCatching {
                taskRepository.refreshDashboard()
                expenseRepository.refreshAll()
                val weekDays = DateTimeHelper.getDaysInWeek(LocalDate.now())
                val counts = weekDays.map { day ->
                    val tasks = taskRepository.getTasksForDate(DateTimeHelper.formatDateForDb(day))
                    tasks.count { it.isCompleted }
                }
                weeklyCounts.value = counts
                prevMonthTotal.value = expenseRepository.getPreviousMonthTotal()
            }
            isRefreshing.value = false
        }
    }
}
