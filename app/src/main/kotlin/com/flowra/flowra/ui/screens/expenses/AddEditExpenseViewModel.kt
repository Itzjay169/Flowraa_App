package com.flowra.flowra.ui.screens.expenses

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.core.util.ValidationHelper
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.data.repository.ExpenseRepository
import com.flowra.flowra.domain.model.Expense
import com.flowra.flowra.domain.scheduler.TaskNotificationScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

data class AddEditExpenseUiState(
    val editingExpenseId: Int? = null,
    val existingCreatedAt: String? = null,
    val amountText: String = "",
    val amountError: String? = null,
    val category: String = AppConstants.expenseCategories.first(),
    val paymentMethod: String = AppConstants.paymentMethods.first(),
    val date: LocalDate = LocalDate.now(),
    val time: LocalTime = LocalTime.now().withSecond(0).withNano(0),
    val note: String = "",
    val currencySymbol: String = AppConstants.DEFAULT_CURRENCY,
    val isSaving: Boolean = false,
) {
    val isEditing: Boolean get() = editingExpenseId != null && editingExpenseId > 0
}

sealed interface AddEditExpenseEvent {
    data class Saved(val message: String) : AddEditExpenseEvent
    data object Deleted : AddEditExpenseEvent
}

@HiltViewModel
class AddEditExpenseViewModel @Inject constructor(
    private val expenseRepository: ExpenseRepository,
    private val settingsManager: SettingsManager,
    private val notificationScheduler: TaskNotificationScheduler,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AddEditExpenseUiState(currencySymbol = settingsManager.currencySymbol),
    )
    val uiState: StateFlow<AddEditExpenseUiState> = _uiState.asStateFlow()

    private val _events = MutableStateFlow<AddEditExpenseEvent?>(null)
    val events: StateFlow<AddEditExpenseEvent?> = _events.asStateFlow()

    private var initializedId: Int? = Int.MIN_VALUE

    fun initialize(expenseId: Int?) {
        if (initializedId == expenseId) return
        initializedId = expenseId

        val symbol = settingsManager.currencySymbol
        if (expenseId != null && expenseId > 0) {
            viewModelScope.launch {
                val existing = expenseRepository.getExpenseById(expenseId)
                if (existing != null) {
                    val parsedDate = runCatching { DateTimeHelper.parseDateFromDb(existing.date) }
                        .getOrElse { LocalDate.now() }
                    val parsedTime = existing.time
                        ?.takeIf { it.contains(":") }
                        ?.let { t ->
                            runCatching {
                                val parts = t.split(":")
                                LocalTime.of(parts[0].toInt(), parts[1].toInt())
                            }.getOrNull()
                        } ?: LocalTime.now().withSecond(0).withNano(0)

                    _uiState.value = AddEditExpenseUiState(
                        editingExpenseId = existing.id,
                        existingCreatedAt = existing.createdAt,
                        amountText = String.format(java.util.Locale.US, "%.2f", existing.amount),
                        category = existing.category,
                        paymentMethod = existing.paymentMethod ?: AppConstants.paymentMethods.first(),
                        date = parsedDate,
                        time = parsedTime,
                        note = existing.note ?: "",
                        currencySymbol = symbol,
                    )
                }
            }
        } else {
            _uiState.value = AddEditExpenseUiState(
                currencySymbol = symbol,
                time = LocalTime.now().withSecond(0).withNano(0),
            )
        }
    }

    fun consumeEvent() {
        _events.value = null
    }

    fun updateAmountText(value: String) {
        _uiState.update { it.copy(amountText = value, amountError = null) }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(category = category) }
    }

    fun selectPaymentMethod(method: String) {
        _uiState.update { it.copy(paymentMethod = method) }
    }

    fun updateDate(date: LocalDate) {
        _uiState.update { it.copy(date = date) }
    }

    fun updateTime(time: LocalTime) {
        _uiState.update { it.copy(time = time) }
    }

    fun updateNote(note: String) {
        _uiState.update { it.copy(note = note) }
    }

    fun saveExpense() {
        val state = _uiState.value
        val amountErr = ValidationHelper.validateAmount(state.amountText.trim())
        if (amountErr != null) {
            _uiState.update { it.copy(amountError = amountErr) }
            return
        }

        val amount = state.amountText.trim().toDouble()
        val nowIso = LocalDateTime.now().toString()
        val expense = Expense(
            id = state.editingExpenseId,
            amount = amount,
            category = state.category,
            note = state.note.trim().ifEmpty { null },
            paymentMethod = state.paymentMethod,
            date = DateTimeHelper.formatDateForDb(state.date),
            time = DateTimeHelper.formatTimeForDb(state.time),
            createdAt = state.existingCreatedAt ?: nowIso,
            updatedAt = nowIso,
        )

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            if (state.isEditing) {
                expenseRepository.updateExpense(expense)
                _uiState.update { it.copy(isSaving = false) }
                _events.value = AddEditExpenseEvent.Saved("Expense updated")
            } else {
                val alerts = expenseRepository.addExpense(
                    expense = expense,
                    overallBudgetLimit = settingsManager.monthlyBudget,
                )
                alerts.forEach { trigger ->
                    notificationScheduler.showBudgetWarning(
                        category = trigger.category,
                        spent = trigger.spent,
                        limit = trigger.limit,
                        symbol = settingsManager.currencySymbol,
                    )
                }
                _uiState.update { it.copy(isSaving = false) }
                _events.value = AddEditExpenseEvent.Saved("Expense added")
            }
        }
    }

    fun deleteExpense() {
        val id = _uiState.value.editingExpenseId ?: return
        viewModelScope.launch {
            expenseRepository.deleteExpense(id)
            _events.value = AddEditExpenseEvent.Deleted
        }
    }
}
