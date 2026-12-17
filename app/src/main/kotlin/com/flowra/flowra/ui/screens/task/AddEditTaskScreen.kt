package com.flowra.flowra.ui.screens.task

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.AccessTimeFilled
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.ui.components.AstryxCard
import com.flowra.flowra.ui.components.AstryxCardVariant
import com.flowra.flowra.ui.components.PrimaryButton
import com.flowra.flowra.ui.theme.AppBrandColors
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun AddEditTaskRoute(
    taskId: Int?,
    initialDate: String?,
    onNavigateBack: (String?) -> Unit,
    viewModel: AddEditTaskViewModel = hiltViewModel(),
) {
    LaunchedEffect(taskId, initialDate) {
        viewModel.initialize(taskId, initialDate)
    }

    val state by viewModel.uiState.collectAsState()
    val event by viewModel.events.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        viewModel.openExactAlarmSettingsIfNeeded()
        viewModel.saveTask(forceOverlap = false)
    }

    LaunchedEffect(event) {
        when (val ev = event) {
            is AddEditTaskEvent.ShowMessage -> {
                snackbarHostState.showSnackbar(ev.message)
                viewModel.consumeEvent()
            }

            is AddEditTaskEvent.Saved -> {
                viewModel.consumeEvent()
                onNavigateBack(ev.message)
            }

            is AddEditTaskEvent.Deleted -> {
                viewModel.consumeEvent()
                onNavigateBack(null)
            }

            null -> Unit
        }
    }

    AddEditTaskScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = { onNavigateBack(null) },
        onDeleteConfirm = viewModel::deleteTask,
        onTitleChange = viewModel::updateTitle,
        onSubjectChange = viewModel::updateSubject,
        onStudyLockChange = viewModel::updateStudyLock,
        onDateChange = viewModel::updateDate,
        onStartTimeChange = viewModel::updateStartTime,
        onEndTimeChange = viewModel::updateEndTime,
        onRepeatTypeChange = viewModel::updateRepeatType,
        onToggleCustomDay = viewModel::toggleCustomDay,
        onPriorityChange = viewModel::updatePriority,
        onNotificationTypeChange = viewModel::updateNotificationType,
        onNotesChange = viewModel::updateNotes,
        onDismissOverlap = viewModel::dismissOverlapDialog,
        onConfirmOverlapSave = { viewModel.saveTask(forceOverlap = true) },
        onSaveClick = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                viewModel.needsNotificationPermission() &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.openExactAlarmSettingsIfNeeded()
                viewModel.saveTask(forceOverlap = false)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditTaskScreen(
    state: AddEditTaskUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBack: () -> Unit,
    onDeleteConfirm: () -> Unit,
    onTitleChange: (String) -> Unit,
    onSubjectChange: (String) -> Unit,
    onStudyLockChange: (Boolean) -> Unit,
    onDateChange: (LocalDate) -> Unit,
    onStartTimeChange: (LocalTime) -> Unit,
    onEndTimeChange: (LocalTime) -> Unit,
    onRepeatTypeChange: (String) -> Unit,
    onToggleCustomDay: (Int) -> Unit,
    onPriorityChange: (String) -> Unit,
    onNotificationTypeChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onDismissOverlap: () -> Unit,
    onConfirmOverlapSave: () -> Unit,
    onSaveClick: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ax.bgBody,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (state.isEditing) "Edit Task" else "Add Task",
                        fontWeight = FontWeight.Bold,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ax.bgBody,
                    titleContentColor = ax.textPrimary,
                ),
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
                                contentDescription = "Delete Task",
                                tint = AppBrandColors.dangerRed,
                            )
                        }
                    }
                },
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
            // Task Title
            OutlinedTextField(
                value = state.title,
                onValueChange = onTitleChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Task Title") },
                placeholder = { Text("e.g. Project review / Math revision") },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                isError = state.titleError != null,
                supportingText = state.titleError?.let { err -> { Text(err) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(AstryxRadius.element),
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Category Dropdown
            SimpleExposedDropdown(
                label = "Category",
                value = state.subject,
                options = state.availableSubjects,
                leadingIcon = Icons.Rounded.Category,
                onSelected = onSubjectChange,
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Study Lock Switch
            if (AppConstants.studyLockSubjects.contains(state.subject)) {
                AstryxCard(
                    modifier = Modifier.fillMaxWidth(),
                    variant = if (state.enableStudyLock) {
                        AstryxCardVariant.TINTED
                    } else {
                        AstryxCardVariant.DEFAULT_CARD
                    },
                    tone = AstryxTone.ACCENT,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LockClock,
                            contentDescription = null,
                            tint = if (state.enableStudyLock) ax.accent else ax.iconSecondary,
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Enable Study Lock when task starts",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                color = ax.textPrimary,
                            )
                            Text(
                                text = "Blocks distracting apps with full-screen focus shield",
                                fontSize = 12.sp,
                                color = ax.textSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = state.enableStudyLock,
                            onCheckedChange = onStudyLockChange,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }

            // Date field
            Box(
                modifier = Modifier
                    .fillMaxWidth()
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
                    shape = RoundedCornerShape(AstryxRadius.element),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Start & End Time row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showStartTimePicker = true },
                ) {
                    OutlinedTextField(
                        value = DateTimeHelper.formatTime(state.startTime),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Start Time") },
                        leadingIcon = { Icon(Icons.Rounded.AccessTime, contentDescription = null) },
                        shape = RoundedCornerShape(AstryxRadius.element),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { showEndTimePicker = true },
                ) {
                    OutlinedTextField(
                        value = DateTimeHelper.formatTime(state.endTime),
                        onValueChange = {},
                        readOnly = true,
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("End Time") },
                        leadingIcon = { Icon(Icons.Rounded.AccessTimeFilled, contentDescription = null) },
                        shape = RoundedCornerShape(AstryxRadius.element),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Repeat Type
            SimpleExposedDropdown(
                label = "Repeat",
                value = state.repeatType,
                options = AppConstants.repeatTypes,
                leadingIcon = Icons.Rounded.Repeat,
                onSelected = onRepeatTypeChange,
            )

            if (state.repeatType == "Custom") {
                Spacer(modifier = Modifier.height(12.dp))
                val dayLabels = listOf(
                    1 to "Mon",
                    2 to "Tue",
                    3 to "Wed",
                    4 to "Thu",
                    5 to "Fri",
                    6 to "Sat",
                    7 to "Sun",
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    dayLabels.forEach { (dayNum, label) ->
                        FilterChip(
                            selected = state.customDays.contains(dayNum),
                            onClick = { onToggleCustomDay(dayNum) },
                            label = { Text(label) },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            // Priority
            SimpleExposedDropdown(
                label = "Priority",
                value = state.priority,
                options = AppConstants.taskPriorities,
                leadingIcon = Icons.Rounded.Flag,
                onSelected = onPriorityChange,
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Notification Type
            SimpleExposedDropdown(
                label = "Notification Type",
                value = state.notificationType,
                options = AppConstants.notificationTypes,
                leadingIcon = Icons.Rounded.Notifications,
                onSelected = onNotificationTypeChange,
            )
            Spacer(modifier = Modifier.height(16.dp))

            // Notes
            OutlinedTextField(
                value = state.notes,
                onValueChange = onNotesChange,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Notes (optional)") },
                placeholder = { Text("Any additional details...") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Notes, contentDescription = null) },
                minLines = 3,
                maxLines = 4,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(AstryxRadius.element),
            )
            Spacer(modifier = Modifier.height(32.dp))

            PrimaryButton(
                label = if (state.isEditing) "Update Task" else "Save Task",
                icon = Icons.Rounded.Check,
                isLoading = state.isSaving,
                fillMaxWidth = true,
                onPressed = onSaveClick,
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showDatePicker) {
        val today = LocalDate.now()
        val minMillis = today.minusDays(365).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val maxMillis = today.plusDays(365).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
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

    if (showStartTimePicker) {
        TimePickerModal(
            title = "Start Time",
            initialTime = state.startTime,
            onDismiss = { showStartTimePicker = false },
            onConfirm = { picked ->
                onStartTimeChange(picked)
                showStartTimePicker = false
            },
        )
    }

    if (showEndTimePicker) {
        TimePickerModal(
            title = "End Time",
            initialTime = state.endTime,
            onDismiss = { showEndTimePicker = false },
            onConfirm = { picked ->
                onEndTimeChange(picked)
                showEndTimePicker = false
            },
        )
    }

    state.overlappingTasks?.let { overlaps ->
        val details = overlaps.joinToString("\n") { t -> "• ${t.title} (${t.startTime}–${t.endTime})" }
        AlertDialog(
            onDismissRequest = onDismissOverlap,
            title = { Text("Time Overlap") },
            text = { Text("This task overlaps with:\n$details\n\nSave anyway?") },
            dismissButton = {
                TextButton(onClick = onDismissOverlap) { Text("Cancel") }
            },
            confirmButton = {
                Button(onClick = onConfirmOverlapSave) { Text("Save Anyway") }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Task") },
            text = { Text("Are you sure you want to delete this task?") },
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
                ) { Text("Delete") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SimpleExposedDropdown(
    label: String,
    value: String,
    options: List<String>,
    leadingIcon: ImageVector,
    onSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
            label = { Text(label) },
            leadingIcon = { Icon(leadingIcon, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            shape = RoundedCornerShape(AstryxRadius.element),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerModal(
    title: String,
    initialTime: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { TimePicker(state = timePickerState) },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(LocalTime.of(timePickerState.hour, timePickerState.minute))
                },
            ) { Text("OK") }
        },
    )
}
