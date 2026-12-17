package com.flowra.flowra.ui.screens.onboarding

import androidx.lifecycle.ViewModel
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.data.preferences.SettingsManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject

data class OnboardingUiState(
    val selectedCurrencyCode: String = AppConstants.DEFAULT_CURRENCY_CODE,
    val selectedCurrencySymbol: String = AppConstants.DEFAULT_CURRENCY,
    val selectedRole: String = AppConstants.ROLE_STUDENT,
    val userName: String = "",
    val monthlyBudgetInput: String = "",
    val showSetupSheet: Boolean = false,
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val settingsManager: SettingsManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun setShowSetupSheet(show: Boolean) {
        _uiState.update { it.copy(showSetupSheet = show) }
    }

    fun updateUserName(name: String) {
        _uiState.update { it.copy(userName = name) }
    }

    fun updateRole(role: String) {
        _uiState.update { it.copy(selectedRole = role) }
    }

    fun updateCurrency(code: String) {
        val symbol = AppConstants.currencies[code] ?: AppConstants.DEFAULT_CURRENCY
        _uiState.update {
            it.copy(
                selectedCurrencyCode = code,
                selectedCurrencySymbol = symbol,
            )
        }
    }

    fun updateBudgetInput(value: String) {
        _uiState.update { it.copy(monthlyBudgetInput = value) }
    }

    fun completeOnboarding() {
        val state = _uiState.value
        val budget = state.monthlyBudgetInput.trim().toDoubleOrNull()?.takeIf { it > 0.0 }
        settingsManager.updateOnboardingSetup(
            currencyCode = state.selectedCurrencyCode,
            currencySymbol = state.selectedCurrencySymbol,
            monthlyBudget = budget,
            userName = state.userName.trim().ifEmpty { null },
            userRole = state.selectedRole,
        )
    }
}
