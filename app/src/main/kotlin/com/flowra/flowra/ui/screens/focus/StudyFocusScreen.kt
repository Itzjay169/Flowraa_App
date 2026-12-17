package com.flowra.flowra.ui.screens.focus

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.ui.components.AstryxBadge
import com.flowra.flowra.ui.components.AstryxCard
import com.flowra.flowra.ui.components.AstryxCardVariant
import com.flowra.flowra.ui.components.CelebrationDialog
import com.flowra.flowra.ui.components.PrimaryButton
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme

@Composable
fun StudyFocusRoute(
    taskId: Int?,
    onBack: () -> Unit,
    viewModel: StudyFocusViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(taskId) {
        viewModel.initialize(taskId)
    }

    StudyFocusScreen(
        state = state,
        onBack = onBack,
        onSelectTask = viewModel::selectTask,
        onSelectPreset = viewModel::selectPreset,
        onSetCustomMinutes = viewModel::setCustomMinutes,
        onToggleTimer = viewModel::toggleTimer,
        onResetTimer = viewModel::resetTimer,
        onCompleteEarly = viewModel::completeSession,
        onDismissCompletion = viewModel::dismissCompletionDialog,
        onConfirmCompletion = onBack,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StudyFocusScreen(
    state: StudyFocusUiState,
    onBack: () -> Unit,
    onSelectTask: (Task?) -> Unit,
    onSelectPreset: (Int) -> Unit,
    onSetCustomMinutes: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onCompleteEarly: () -> Unit,
    onDismissCompletion: () -> Unit,
    onConfirmCompletion: () -> Unit = onDismissCompletion,
) {
    val ax = LocalAstryxTheme.current
    val haptic = LocalHapticFeedback.current
    val warnColor = ax.tone(AstryxTone.WARNING).solid
    val successColor = ax.tone(AstryxTone.SUCCESS).solid

    var taskDropdownExpanded by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.completionSummary) {
        if (state.completionSummary != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Scaffold(
        containerColor = ax.bgBody,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Focus Mode",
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
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onResetTimer()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset Timer",
                            tint = ax.iconPrimary,
                        )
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
                .padding(vertical = 12.dp),
        ) {
            // Task selector dropdown
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                ExposedDropdownMenuBox(
                    expanded = taskDropdownExpanded && !state.isRunning,
                    onExpandedChange = {
                        if (!state.isRunning) {
                            taskDropdownExpanded = !taskDropdownExpanded
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    val selectedLabel = state.selectedTask?.let { "${it.title} (${it.startTime})" }
                        ?: "General Focus Session"
                    OutlinedTextField(
                        value = selectedLabel,
                        onValueChange = {},
                        readOnly = true,
                        enabled = !state.isRunning,
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                        label = { Text("Focusing on task (optional)") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.TaskAlt,
                                contentDescription = null,
                            )
                        },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(
                                expanded = taskDropdownExpanded && !state.isRunning,
                            )
                        },
                        shape = RoundedCornerShape(AstryxRadius.element),
                    )
                    ExposedDropdownMenu(
                        expanded = taskDropdownExpanded && !state.isRunning,
                        onDismissRequest = { taskDropdownExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("General Focus Session") },
                            onClick = {
                                onSelectTask(null)
                                taskDropdownExpanded = false
                            },
                        )
                        state.availableTasks.forEach { task ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "${task.title} (${task.startTime})",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                onClick = {
                                    onSelectTask(task)
                                    taskDropdownExpanded = false
                                },
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Elevated Astryx focus dial card
            AstryxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(18.dp),
                elevation = AstryxElevation.MED,
                customBorderColor = if (state.isRunning) ax.accent.copy(alpha = 0.4f) else null,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.size(176.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            progress = { state.progress },
                            modifier = Modifier.fillMaxSize(),
                            strokeWidth = 8.dp,
                            trackColor = ax.track,
                            color = ax.accent,
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = state.formattedRemainingTime,
                                fontSize = 40.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.5.sp,
                                color = ax.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            AstryxBadge(
                                label = if (state.isRunning) "FOCUSING" else "READY",
                                tone = if (state.isRunning) AstryxTone.ACCENT else AstryxTone.NEUTRAL,
                                showStatusDot = state.isRunning,
                                isPulsing = state.isRunning,
                                isCompact = true,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "“${state.currentQuote}”",
                        fontSize = 13.sp,
                        fontStyle = FontStyle.Italic,
                        color = ax.textSecondary,
                        lineHeight = 18.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Preset & Custom duration chips
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudyFocusUiState.PRESET_MINUTES.forEach { minutes ->
                    val isSelected = state.selectedMinutes == minutes && state.customMinutes == null
                    val isBreak = minutes <= 15
                    FilterChip(
                        selected = isSelected,
                        enabled = !state.isRunning,
                        onClick = { onSelectPreset(minutes) },
                        label = {
                            Text(
                                text = if (isBreak) "${minutes}m Break" else "${minutes}m Study",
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

                val hasCustom = state.customMinutes != null
                FilterChip(
                    selected = hasCustom,
                    enabled = !state.isRunning,
                    onClick = { showCustomDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.EditCalendar,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (hasCustom) ax.accent else ax.iconSecondary,
                        )
                    },
                    label = {
                        Text(
                            text = if (state.customMinutes != null) "${state.customMinutes}m Custom" else "Custom",
                            fontWeight = if (hasCustom) FontWeight.Bold else FontWeight.Medium,
                            color = if (hasCustom) ax.accent else ax.textPrimary,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ax.accentMuted,
                        selectedLabelColor = ax.accent,
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (hasCustom) ax.accent else ax.border,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrimaryButton(
                    label = if (state.isRunning) "Pause" else "Start Focus",
                    icon = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    color = if (state.isRunning) warnColor else ax.accent,
                    modifier = Modifier.weight(1f),
                    onPressed = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleTimer()
                    },
                )

                if (state.canCompleteEarly) {
                    Spacer(modifier = Modifier.width(12.dp))
                    AstryxCard(
                        modifier = Modifier
                            .semantics { contentDescription = "Complete Session" }
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCompleteEarly()
                            },
                        variant = AstryxCardVariant.TINTED,
                        tone = AstryxTone.SUCCESS,
                        contentPadding = PaddingValues(10.dp),
                        cornerRadius = AstryxRadius.element,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Complete Session",
                            tint = successColor,
                        )
                    }
                }
            }
        }
    }

    if (showCustomDialog) {
        CustomFocusTimerDialog(
            initialMinutes = state.customMinutes,
            onDismiss = { showCustomDialog = false },
            onConfirm = { mins ->
                showCustomDialog = false
                onSetCustomMinutes(mins)
            },
        )
    }

    state.completionSummary?.let { summary ->
        CelebrationDialog(
            title = summary.title,
            subtitle = summary.subtitle,
            durationMinutes = summary.durationMinutes,
            onDismiss = onDismissCompletion,
            onConfirm = onConfirmCompletion,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomFocusTimerDialog(
    initialMinutes: Int?,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    val ax = LocalAstryxTheme.current
    var input by remember { mutableStateOf(initialMinutes?.toString() ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = ax.accent,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Custom Focus Timer")
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Enter duration in minutes:")
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = input,
                    onValueChange = { raw ->
                        val digitsOnly = raw.filter { it.isDigit() }
                        input = digitsOnly
                        errorMessage = null
                    },
                    singleLine = true,
                    placeholder = { Text("e.g. 30") },
                    suffix = { Text("min") },
                    leadingIcon = {
                        Icon(Icons.Rounded.HourglassTop, contentDescription = null)
                    },
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg -> { Text(msg) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Quick presets:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StudyFocusUiState.CUSTOM_QUICK_PRESETS.forEach { mins ->
                        AssistChip(
                            label = { Text("${mins}m") },
                            onClick = {
                                input = mins.toString()
                                errorMessage = null
                            },
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = input.trim().toIntOrNull()
                    when {
                        value == null || value <= 0 -> {
                            errorMessage = "Please enter minutes greater than 0"
                        }

                        value > 720 -> {
                            errorMessage = "Maximum duration is 720 minutes (12h)"
                        }

                        else -> onConfirm(value)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ax.accent),
            ) {
                Text("Set Timer")
            }
        },
    )
}
