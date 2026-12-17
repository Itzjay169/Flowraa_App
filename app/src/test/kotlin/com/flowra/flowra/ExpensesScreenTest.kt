package com.flowra.flowra

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTextExactly
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.flowra.flowra.data.repository.ExpenseDashboardSnapshot
import com.flowra.flowra.domain.model.AppSettings
import com.flowra.flowra.domain.model.DailyExpenseTrend
import com.flowra.flowra.domain.model.Expense
import com.flowra.flowra.ui.screens.expenses.AddEditExpenseScreen
import com.flowra.flowra.ui.screens.expenses.AddEditExpenseUiState
import com.flowra.flowra.ui.screens.expenses.ExpensesScreen
import com.flowra.flowra.ui.screens.expenses.ExpensesUiState
import com.flowra.flowra.ui.theme.FlowraaTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h915dp", application = android.app.Application::class)
class ExpensesScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersTitleStatCardsSearchCategoryChipsAndEmptyState() {
        composeRule.setContent {
            FlowraaTheme {
                ExpensesScreen(
                    state = ExpensesUiState(),
                    onRefresh = {},
                    onSelectGroupBy = {},
                    onSearchQueryChange = {},
                    onSelectCategory = {},
                    onClearFilters = {},
                    onAddExpense = {},
                    onEditExpense = {},
                    onDeleteExpense = {},
                )
            }
        }

        // AppBar + SectionHeader both show "Expenses"
        assertTrue(composeRule.onAllNodesWithText("Expenses").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithText("Today").assertIsDisplayed()
        composeRule.onNodeWithText("This Month").assertIsDisplayed()
        composeRule.onNodeWithTag("expenses_list").performScrollToNode(hasText("No expenses yet"))
        composeRule.onNodeWithText("Search expenses...").assertIsDisplayed()
        composeRule.onNodeWithText("All").assertIsDisplayed()
        composeRule.onNodeWithText("Food").assertIsDisplayed()
        composeRule.onNodeWithText("Travel").assertIsDisplayed()
        composeRule.onNodeWithText("No expenses yet").assertIsDisplayed()
        composeRule.onNodeWithText("Tap + to log your first expense").assertIsDisplayed()
    }

    @Test
    fun allowsSelectingCategoryFilterTypingSearchAndRenderingCharts() {
        val sampleExpense = Expense(
            id = 1,
            amount = 240.0,
            category = "Food",
            note = "Team Lunch",
            paymentMethod = "UPI",
            date = "2026-10-15",
            time = "13:15",
            createdAt = "2026-10-15T13:15:00",
            updatedAt = "2026-10-15T13:15:00",
        )
        var state by mutableStateOf(
            ExpensesUiState(
                settings = AppSettings(monthlyBudget = 5000.0, currencySymbol = "₹"),
                snapshot = ExpenseDashboardSnapshot(
                    todayExpenses = listOf(sampleExpense),
                    monthExpenses = listOf(sampleExpense),
                    allExpenses = listOf(sampleExpense),
                    todayTotal = 240.0,
                    monthTotal = 240.0,
                    categoryTotals = mapOf("Food" to 240.0),
                    dailyTrend = listOf(
                        DailyExpenseTrend("2026-10-14", 100.0),
                        DailyExpenseTrend("2026-10-15", 240.0),
                    ),
                ),
            ),
        )

        composeRule.setContent {
            FlowraaTheme {
                ExpensesScreen(
                    state = state,
                    onRefresh = {},
                    onSelectGroupBy = { state = state.copy(groupBy = it) },
                    onSearchQueryChange = { state = state.copy(searchQuery = it) },
                    onSelectCategory = { state = state.copy(selectedCategory = it) },
                    onClearFilters = { state = state.copy(searchQuery = "", selectedCategory = "All") },
                    onAddExpense = {},
                    onEditExpense = {},
                    onDeleteExpense = {},
                )
            }
        }

        composeRule.onNodeWithText("Monthly Budget").assertIsDisplayed()
        composeRule.onNodeWithText("By Category").assertIsDisplayed()
        composeRule.onNodeWithText("Last 30 Days Trend").assertIsDisplayed()

        composeRule.onNodeWithTag("expenses_list").performScrollToNode(hasText("Team Lunch"))
        composeRule.onNodeWithText("Team Lunch").assertIsDisplayed()

        composeRule.onNode(hasTextExactly("Food") and hasClickAction()).performClick()
        assertEquals("Food", state.selectedCategory)

        composeRule.onNode(hasSetTextAction()).performTextInput("Lunch")
        composeRule.onNodeWithText("Lunch").assertIsDisplayed()
    }

    @Test
    fun addEditExpenseFormValidatesInputAndSelectsCategory() {
        var selectedCategory = "Food"
        var savedCalled = false
        var amount by mutableStateOf("")

        composeRule.setContent {
            FlowraaTheme {
                AddEditExpenseScreen(
                    state = AddEditExpenseUiState(
                        amountText = amount,
                        category = selectedCategory,
                    ),
                    onBack = {},
                    onDeleteConfirm = {},
                    onAmountChange = { amount = it },
                    onSelectCategory = { selectedCategory = it },
                    onSelectPaymentMethod = {},
                    onDateChange = {},
                    onTimeChange = {},
                    onNoteChange = {},
                    onSaveClick = { savedCalled = true },
                )
            }
        }

        composeRule.onNodeWithText("Add Expense").assertIsDisplayed()
        composeRule.onNodeWithText("Travel").performClick()
        assertEquals("Travel", selectedCategory)

        composeRule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("350")
        assertEquals("350", amount)

        composeRule.onNodeWithText("Save Expense").performClick()
        assertTrue(savedCalled)
    }
}
