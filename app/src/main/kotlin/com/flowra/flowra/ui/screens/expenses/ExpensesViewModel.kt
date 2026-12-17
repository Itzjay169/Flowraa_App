package com.flowra.flowra.ui.screens.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowra.flowra.core.util.ExpenseGrouper
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.data.repository.ExpenseDashboardSnapshot
import com.flowra.flowra.data.repository.ExpenseRepository
import com.flowra.flowra.domain.model.AppSettings
import com.flowra.flowra.domain.model.Expense
import com.flowra.flowra.domain.model.ExpenseGroup
import com.flowra.flowra.domain.model.ExpenseGroupBy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private data class ExpenseFilterState(
    val groupBy: ExpenseGroupBy = ExpenseGroupBy.DAY,
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val isRefreshing: Boolean = false,
)

data class ExpensesUiState(
    val snapshot: ExpenseDashboardSnapshot = ExpenseDashboardSnapshot(),
    val settings: AppSettings = AppSettings(),
    val groupBy: ExpenseGroupBy = ExpenseGroupBy.DAY,
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val isRefreshing: Boolean = false,
) {
    val currencySymbol: String get() = settings.currencySymbol
    val baseExpenses: List<Expense>
        get() = snapshot.allExpenses.ifEmpty { snapshot.monthExpenses }

    val filteredExpenses: List<Expense>
        get() = baseExpenses.filter { e ->
            val matchesCategory = selectedCategory == "All" || e.category == selectedCategory
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                e.category.contains(q, ignoreCase = true) ||
                (e.note?.contains(q, ignoreCase = true) == true)
            matchesCategory && matchesQuery
        }

    val groupedExpenses: List<ExpenseGroup>
        get() = ExpenseGrouper.groupExpenses(
            expenses = filteredExpenses,
            groupBy = groupBy,
        )
}

@HiltViewModel
class ExpensesViewModel @Inject constructor(
    private val expenseRepository: ExpenseRepository,
    settingsManager: SettingsManager,
) : ViewModel() {

    private val filters = MutableStateFlow(ExpenseFilterState())

    val uiState: StateFlow<ExpensesUiState> = combine(
        expenseRepository.dashboard,
        settingsManager.settingsFlow,
        filters,
    ) { dashboard, settings, f ->
        ExpensesUiState(
            snapshot = dashboard,
            settings = settings,
            groupBy = f.groupBy,
            searchQuery = f.searchQuery,
            selectedCategory = f.selectedCategory,
            isRefreshing = f.isRefreshing,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ExpensesUiState(),
    )

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            filters.update { it.copy(isRefreshing = true) }
            runCatching { expenseRepository.refreshAll() }
            filters.update { it.copy(isRefreshing = false) }
        }
    }

    fun selectGroupBy(groupBy: ExpenseGroupBy) {
        filters.update { it.copy(groupBy = groupBy) }
    }

    fun updateSearchQuery(query: String) {
        filters.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: String) {
        filters.update { it.copy(selectedCategory = category) }
    }

    fun clearFilters() {
        filters.update { it.copy(searchQuery = "", selectedCategory = "All") }
    }

    fun deleteExpense(expenseId: Int) {
        viewModelScope.launch {
            expenseRepository.deleteExpense(expenseId)
        }
    }
}
