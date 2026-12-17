package com.flowra.flowra.ui.screens.expenses

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.ui.components.PrimaryButton
import com.flowra.flowra.ui.screens.task.SimpleExposedDropdown
import com.flowra.flowra.ui.screens.task.TimePickerModal
import com.flowra.flowra.ui.theme.AppBrandColors
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun AddEditExpenseRoute(
    expenseId: Int?,
    onNavigateBack: (String?) -> Unit,
    viewModel: AddEditExpenseViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val event by viewModel.events.collectAsState()

    LaunchedEffect(expenseId) {
        viewModel.initialize(expenseId)
    }

    LaunchedEffect(event) {
        when (val ev = event) {
            is AddEditExpenseEvent.Saved -> {
                viewModel.consumeEvent()
                onNavigateBack(ev.message)
            }

            AddEditExpenseEvent.Deleted -> {
                viewModel.consumeEvent()
                onNavigateBack(null)
            }

            null -> Unit
        }
    }

    AddEditExpenseScreen(
        state = state,
        onBack = { onNavigateBack(null) },
        onDeleteConfirm = viewModel::deleteExpense,
        onAmountChange = viewModel::updateAmountText,
        onSelectCategory = viewModel::selectCategory,
        onSelectPaymentMethod = viewModel::selectPaymentMethod,
        onDateChange = viewModel::updateDate,
        onTimeChange = viewModel::updateTime,
        onNoteChange = viewModel::updateNote,
        onSaveClick = viewModel::saveExpense,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditExpenseScreen(
    state: AddEditExpenseUiState,
    onBack: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onAmountChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectPaymentMethod: (String) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onTimeChange: (LocalTime) -> Unit,
    onNoteChange: (String) -> Unit,
    onSaveClick: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ax.bgBody,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isEditing) "Edit Expense" else "Add Expense",
                        fontWeight = FontWeight.Bold,
                        color = ax.textPrimary,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = ax.iconPrimary,
                        )
                    }
                },
                actions = {
                    if (state.isEditing) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Expense",
                                tint = AppBrandColors.dangerRed,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ax.bgBody,
                    titleContentColor = ax.textPrimary,
                ),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            // Amount
            OutlinedTextField(
                value = state.amountText,
                onValueChange = onAmountChange,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Amount") },
                prefix = { Text("${state.currencySymbol} ") },
                leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null) },
                textStyle = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                isError = state.amountError != null,
                supportingText = state.amountError?.let { err -> { Text(err) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(AstryxRadius.element),
            )
            Spacer(modifier = Modifier.height(20.dp))

            // Category pills
            Text(
                text = "Category",
                fontWeight = FontWeight.SemiBold,
                color = ax.textPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AppConstants.expenseCategories.forEach { cat ->
                    val isSelected = state.category == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectCategory(cat) },
                        label = {
                            Text(
                                text = cat,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) ax.accent else ax.textPrimary,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ax.accentMuted,
                            selectedLabelColor = ax.accent,
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) ax.accent else ax.border,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))

            // Payment method
            SimpleExposedDropdown(
                label = "Payment Method",
                value = state.paymentMethod,
                options = AppConstants.paymentMethods,
                leadingIcon = Icons.Rounded.Payment,
                onSelected = onSelectPaymentMethod,
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Date & Time
            Row(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .weight(3f)
                        .clickable { showDatePicker = true },
                ) {
                    OutlinedTextField(
                        value = DateTimeHelper.formatDate(state.date),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Date") },
                        leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(AstryxRadius.element),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .weight(2f)
                        .clickable { showTimePicker = true },
                ) {
                    OutlinedTextField(
                        value = DateTimeHelper.formatTime(state.time),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Time") },
                        leadingIcon = { Icon(Icons.Rounded.AccessTime, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(AstryxRadius.element),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Note
            OutlinedTextField(
                value = state.note,
                onValueChange = onNoteChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Note (optional)") },
                placeholder = { Text("What was this expense for?") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null) },
                minLines = 2,
                maxLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(AstryxRadius.element),
            )
            Spacer(modifier = Modifier.height(32.dp))

            PrimaryButton(
                label = if (state.isEditing) "Update Expense" else "Save Expense",
                icon = Icons.Rounded.Check,
                isLoading = state.isSaving,
                fillMaxWidth = true,
                onPressed = onSaveClick,
            )
        }
    }

    if (showDatePicker) {
        val today = LocalDate.now()
        val minMillis = today.minusDays(365).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val maxMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = state.date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                    utcTimeMillis in minMillis..maxMillis
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        dateState.selectedDateMillis?.let { millis ->
                            onDateChange(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                        }
                        showDatePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = dateState)
        }
    }

    if (showTimePicker) {
        TimePickerModal(
            title = "Select Time",
            initialTime = state.time,
            onDismiss = { showTimePicker = false },
            onConfirm = { t ->
                onTimeChange(t)
                showTimePicker = false
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            title = { Text("Delete Expense") },
            text = { Text("Are you sure?") },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteConfirm()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AppBrandColors.dangerRed),
                ) {
                    Text("Delete")
                }
            },
        )
    }
}
