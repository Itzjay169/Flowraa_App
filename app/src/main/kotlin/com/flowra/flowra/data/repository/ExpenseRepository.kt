package com.flowra.flowra.data.repository

import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.core.util.ExpenseGrouper
import com.flowra.flowra.data.local.dao.BudgetDao
import com.flowra.flowra.data.local.dao.ExpenseDao
import com.flowra.flowra.data.local.entity.BudgetEntity
import com.flowra.flowra.data.local.entity.ExpenseEntity
import com.flowra.flowra.domain.model.Budget
import com.flowra.flowra.domain.model.DailyExpenseTrend
import com.flowra.flowra.domain.model.Expense
import com.flowra.flowra.domain.model.ExpenseGroup
import com.flowra.flowra.domain.model.ExpenseGroupBy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class ExpenseDashboardSnapshot(
    val todayExpenses: List<Expense> = emptyList(),
    val monthExpenses: List<Expense> = emptyList(),
    val allExpenses: List<Expense> = emptyList(),
    val todayTotal: Double = 0.0,
    val monthTotal: Double = 0.0,
    val categoryTotals: Map<String, Double> = emptyMap(),
    val budgets: List<Budget> = emptyList(),
    val dailyTrend: List<DailyExpenseTrend> = emptyList(),
) {
    val topCategory: String
        get() = categoryTotals.maxByOrNull { it.value }?.key ?: "None"

    fun dailyAverage(today: LocalDate = LocalDate.now()): Double {
        if (monthExpenses.isEmpty()) return 0.0
        val daysElapsed = today.dayOfMonth.coerceAtLeast(1)
        return monthTotal / daysElapsed
    }

    fun getMostExpensiveDay(): String {
        if (dailyTrend.isEmpty()) return "N/A"
        val maxDay = dailyTrend.maxByOrNull { it.total }
        if (maxDay == null || maxDay.total <= 0.0) return "N/A"
        return runCatching {
            DateTimeHelper.formatDateShort(DateTimeHelper.parseDateFromDb(maxDay.date))
        }.getOrElse { maxDay.date }
    }
}

data class BudgetAlertTrigger(
    val category: String,
    val spent: Double,
    val limit: Double,
)

@Singleton
class ExpenseRepository @Inject constructor(
    private val expenseDao: ExpenseDao,
    private val budgetDao: BudgetDao,
) {
    private val _dashboard = MutableStateFlow(ExpenseDashboardSnapshot())
    val dashboard: StateFlow<ExpenseDashboardSnapshot> = _dashboard.asStateFlow()

    suspend fun refreshAll(today: LocalDate = LocalDate.now()): ExpenseDashboardSnapshot {
        val todayStr = DateTimeHelper.formatDateForDb(today)
        val monthStr = DateTimeHelper.formatMonthForDb(today)
        val trendStart = DateTimeHelper.formatDateForDb(today.minusDays(30))

        val todayExpenses = expenseDao.getByDate(todayStr).map { it.toDomain() }
        val todayTotal = expenseDao.getTotalForDate(todayStr)
        val monthExpenses = expenseDao.getByMonth("$monthStr%").map { it.toDomain() }
        val monthTotal = expenseDao.getTotalForMonth("$monthStr%")
        val categoryTotals = expenseDao.getByCategoryForMonth("$monthStr%")
            .associate { it.category to it.total }
        val budgets = budgetDao.getForMonth(monthStr).map { it.toDomain() }
        val dailyTrend = expenseDao.getDailyTrend(trendStart, todayStr)
            .map { DailyExpenseTrend(it.date, it.total) }
        val allExpenses = expenseDao.getAll().map { it.toDomain() }

        val snapshot = ExpenseDashboardSnapshot(
            todayExpenses = todayExpenses,
            monthExpenses = monthExpenses,
            allExpenses = allExpenses,
            todayTotal = todayTotal,
            monthTotal = monthTotal,
            categoryTotals = categoryTotals,
            budgets = budgets,
            dailyTrend = dailyTrend,
        )
        _dashboard.value = snapshot
        return snapshot
    }

    suspend fun getAllExpenses(): List<Expense> =
        expenseDao.getAll().map { it.toDomain() }

    suspend fun getExpenseById(id: Int): Expense? =
        expenseDao.getById(id)?.toDomain()

    suspend fun getExpensesForDateRange(start: LocalDate, end: LocalDate): List<Expense> =
        expenseDao.getByDateRange(
            DateTimeHelper.formatDateForDb(start),
            DateTimeHelper.formatDateForDb(end),
        ).map { it.toDomain() }

    suspend fun addExpense(expense: Expense, overallBudgetLimit: Double): List<BudgetAlertTrigger> {
        expenseDao.insert(ExpenseEntity.fromDomain(expense.copy(id = null)))
        val snapshot = refreshAll()
        return evaluateBudgetAlerts(expense.category, snapshot, overallBudgetLimit)
    }

    suspend fun updateExpense(expense: Expense): Boolean {
        val updated = expenseDao.update(ExpenseEntity.fromDomain(expense))
        refreshAll()
        return updated > 0
    }

    suspend fun deleteExpense(id: Int): Boolean {
        val deleted = expenseDao.deleteById(id)
        refreshAll()
        return deleted > 0
    }

    suspend fun setBudget(category: String, monthlyLimit: Double, month: String) {
        val existing = budgetDao.getForCategory(category, month)
        if (existing == null) {
            budgetDao.insert(
                BudgetEntity(
                    category = category,
                    monthlyLimit = monthlyLimit,
                    month = month,
                ),
            )
        } else {
            budgetDao.updateLimit(category, month, monthlyLimit)
        }
        refreshAll()
    }

    suspend fun getPreviousMonthTotal(today: LocalDate = LocalDate.now()): Double {
        val prevMonth = today.withDayOfMonth(1).minusMonths(1)
        val monthStr = DateTimeHelper.formatMonthForDb(prevMonth)
        return expenseDao.getTotalForMonth("$monthStr%")
    }

    fun groupExpenses(
        expenses: List<Expense>,
        groupBy: ExpenseGroupBy,
        today: LocalDate = LocalDate.now(),
    ): List<ExpenseGroup> = ExpenseGrouper.groupExpenses(expenses, groupBy, today)

    private fun evaluateBudgetAlerts(
        category: String,
        snapshot: ExpenseDashboardSnapshot,
        overallBudgetLimit: Double,
    ): List<BudgetAlertTrigger> {
        val alerts = mutableListOf<BudgetAlertTrigger>()
        val catBudget = snapshot.budgets.firstOrNull { it.category == category }
        if (catBudget != null && catBudget.monthlyLimit > 0.0) {
            val catSpent = snapshot.categoryTotals[category] ?: 0.0
            if (catSpent / catBudget.monthlyLimit >= 0.8) {
                alerts.add(BudgetAlertTrigger(category, catSpent, catBudget.monthlyLimit))
            }
        }
        if (overallBudgetLimit > 0.0) {
            val overallPercent = snapshot.monthTotal / overallBudgetLimit
            if (overallPercent >= 0.8) {
                alerts.add(BudgetAlertTrigger("Overall", snapshot.monthTotal, overallBudgetLimit))
            }
        }
        return alerts
    }
}
