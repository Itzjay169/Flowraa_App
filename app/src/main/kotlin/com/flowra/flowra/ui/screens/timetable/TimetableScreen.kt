package com.flowra.flowra.ui.screens.timetable

import com.flowra.flowra.ui.motion.entrance
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.ui.components.AstryxBadge
import com.flowra.flowra.ui.components.AstryxButton
import com.flowra.flowra.ui.components.AstryxButtonSize
import com.flowra.flowra.ui.components.AstryxButtonVariant
import com.flowra.flowra.ui.components.AstryxCard
import com.flowra.flowra.ui.components.EmptyState
import com.flowra.flowra.ui.components.PermissionBanner
import com.flowra.flowra.ui.components.ScrollingButtonLabel
import com.flowra.flowra.ui.components.TaskCard
import com.flowra.flowra.ui.theme.AstryxMotion
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxSpacing
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun TimetableRoute(
    onAddTask: (String) -> Unit,
    onEditTask: (Int) -> Unit,
    onFocusTask: (Int?) -> Unit,
    viewModel: TimetableViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh(isPullRefresh = false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.refreshPermissionsAndReschedule()
        } else {
            viewModel.openNotificationSettings()
        }
    }

    TimetableScreen(
        state = state,
        onSelectDate = viewModel::selectDate,
        onSelectSubject = viewModel::selectSubject,
        onRefresh = { viewModel.refresh(isPullRefresh = true) },
        onFixNotification = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.openNotificationSettings()
            }
        },
        onFixAlarm = viewModel::openExactAlarmSettings,
        onAddTask = {
            onAddTask(DateTimeHelper.formatDateForDb(state.selectedDate))
        },
        onEditTask = onEditTask,
        onFocusTask = onFocusTask,
        onStartTask = viewModel::startTask,
        onCompleteTask = viewModel::completeTask,
        onDeleteTask = viewModel::deleteTask,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    state: TimetableUiState,
    onSelectDate: (LocalDate) -> Unit,
    onSelectSubject: (String) -> Unit,
    onRefresh: () -> Unit,
    onFixNotification: () -> Unit,
    onFixAlarm: () -> Unit,
    onAddTask: () -> Unit,
    onEditTask: (Int) -> Unit,
    onFocusTask: (Int?) -> Unit,
    onStartTask: (Int) -> Unit,
    onCompleteTask: (Int) -> Unit,
    onDeleteTask: (Int) -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val errColor = ax.tone(AstryxTone.ERROR).solid
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingDeleteTask by remember { mutableStateOf<Task?>(null) }

    Scaffold(
        containerColor = ax.bgBody,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Timetable",
                        fontWeight = FontWeight.Bold,
                        color = ax.textPrimary,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ax.bgBody,
                    titleContentColor = ax.textPrimary,
                ),
                actions = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Pick Date",
                            tint = ax.iconPrimary,
                        )
                    }
                    IconButton(onClick = { onSelectDate(LocalDate.now()) }) {
                        Icon(
                            imageVector = Icons.Rounded.Today,
                            contentDescription = "Go to Today",
                            tint = ax.iconPrimary,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddTask,
                containerColor = ax.accent,
                contentColor = ax.onAccent,
                shape = RoundedCornerShape(AstryxRadius.container),
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add Task")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            PermissionBanner(
                showNotificationWarning = !state.permissions.notification,
                showExactAlarmWarning = !state.permissions.exactAlarm,
                onFixNotification = onFixNotification,
                onFixAlarm = onFixAlarm,
            )

            WeekSelectorStrip(
                selectedDate = state.selectedDate,
                onSelectDate = onSelectDate,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AstryxSpacing.base, vertical = AstryxSpacing.sm),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (DateTimeHelper.isToday(state.selectedDate)) {
                        "Today"
                    } else {
                        DateTimeHelper.formatDate(state.selectedDate)
                    },
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = ax.textPrimary,
                    letterSpacing = (-0.2).sp,
                )
                if (state.dayTasks.isNotEmpty()) {
                    AstryxBadge(
                        label = "${state.completedCount}/${state.totalCount} done (${state.completionPercent}%)",
                        tone = AstryxTone.SUCCESS,
                        icon = Icons.Rounded.CheckCircle,
                        isCompact = true,
                    )
                }
            }

            // Subject filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = AstryxSpacing.base, vertical = AstryxSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(AstryxSpacing.s6),
            ) {
                (listOf("All") + AppConstants.taskSubjects).forEach { subject ->
                    val isSelected = state.selectedSubject == subject
                    val chipBg by animateColorAsState(
                        targetValue = if (isSelected) ax.accent else ax.bgCard,
                        animationSpec = tween(durationMillis = AstryxMotion.FAST_MS),
                        label = "subjectChipBg",
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(AstryxRadius.full))
                            .background(chipBg)
                            .border(
                                BorderStroke(1.dp, if (isSelected) ax.accent else ax.border),
                                RoundedCornerShape(AstryxRadius.full),
                            )
                            .clickable { onSelectSubject(subject) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        ScrollingButtonLabel(
                            text = subject,
                            maxWidth = 105.dp,
                            autoScroll = true,
                            style = TextStyle(
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) ax.onAccent else ax.textSecondary,
                            ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(AstryxSpacing.xs))

            val filteredTasks = state.filteredTasks
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    state.isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = ax.accent)
                        }
                    }

                    state.dayTasks.isEmpty() -> {
                        EmptyState(
                            title = "No tasks",
                            subtitle = "No study sessions scheduled for this day",
                            icon = Icons.AutoMirrored.Rounded.EventNote,
                            buttonLabel = "Add Task",
                            onAction = onAddTask,
                        )
                    }

                    filteredTasks.isEmpty() -> {
                        EmptyState(
                            title = "No ${state.selectedSubject} tasks",
                            subtitle = "No study sessions found under this subject filter",
                            icon = Icons.Rounded.FilterAltOff,
                            buttonLabel = "Show All",
                            onAction = { onSelectSubject("All") },
                        )
                    }

                    else -> {
                        PullToRefreshBox(
                            isRefreshing = state.isRefreshing,
                            onRefresh = onRefresh,
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(bottom = 100.dp),
                            ) {
                                itemsIndexed(
                                    items = filteredTasks,
                                    key = { _, task -> task.id ?: task.hashCode() },
                                ) { index, task ->
                                    val dismissState = rememberSwipeToDismissBoxState(
                                        confirmValueChange = { value ->
                                            if (value == SwipeToDismissBoxValue.EndToStart) {
                                                pendingDeleteTask = task
                                            }
                                            false
                                        },
                                    )
                                    SwipeToDismissBox(
                                        modifier = Modifier.entrance(index),
                                        state = dismissState,
                                        enableDismissFromStartToEnd = false,
                                        backgroundContent = {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(vertical = 5.dp, horizontal = 16.dp)
                                                    .clip(RoundedCornerShape(AstryxRadius.container))
                                                    .background(errColor)
                                                    .padding(end = 24.dp),
                                                contentAlignment = Alignment.CenterEnd,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Delete,
                                                    contentDescription = "Delete Task",
                                                    tint = Color.White,
                                                )
                                            }
                                        },
                                    ) {
                                        TaskCard(
                                            task = task,
                                            onTap = { task.id?.let(onEditTask) },
                                            onFocus = { onFocusTask(task.id) },
                                            onStart = if (task.isUpcoming && task.id != null) {
                                                { onStartTask(task.id) }
                                            } else null,
                                            onComplete = if (task.isRunning && task.id != null) {
                                                { onCompleteTask(task.id) }
                                            } else null,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val today = LocalDate.now()
        val minMillis = today.minusDays(365).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val maxMillis = today.plusDays(365).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.selectedDate
                .atStartOfDay(ZoneOffset.UTC)
                .toInstant()
                .toEpochMilli(),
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
                        val millis = datePickerState.selectedDateMillis
                        if (millis != null) {
                            val picked = Instant.ofEpochMilli(millis)
                                .atZone(ZoneOffset.UTC)
                                .toLocalDate()
                            onSelectDate(picked)
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }

    pendingDeleteTask?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTask = null },
            title = { Text("Delete Task") },
            text = { Text("Delete \"${task.title}\"?") },
            confirmButton = {
                AstryxButton(
                    label = "Delete",
                    variant = AstryxButtonVariant.DESTRUCTIVE,
                    size = AstryxButtonSize.SM,
                    customColor = errColor,
                    onClick = {
                        task.id?.let(onDeleteTask)
                        pendingDeleteTask = null
                    },
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTask = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun WeekSelectorStrip(
    selectedDate: LocalDate,
    onSelectDate: (LocalDate) -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val weekDays = DateTimeHelper.getDaysInWeek(selectedDate)

    AstryxCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AstryxSpacing.base, vertical = AstryxSpacing.xs),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = AstryxSpacing.sm),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            weekDays.forEach { day ->
                val isSelected = day == selectedDate
                val isToday = DateTimeHelper.isToday(day)
                val bg = when {
                    isSelected -> ax.accent
                    isToday -> ax.accentMuted
                    else -> Color.Transparent
                }
                val shape = RoundedCornerShape(AstryxRadius.element)

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 2.dp)
                        .clip(shape)
                        .background(bg)
                        .then(
                            if (isToday && !isSelected) {
                                Modifier.border(
                                    1.dp,
                                    ax.accent.copy(alpha = 0.45f),
                                    shape,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .clickable { onSelectDate(day) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = DateTimeHelper.formatDayOfWeekShort(day),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) ax.onAccent else ax.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "${day.dayOfMonth}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) ax.onAccent else ax.textPrimary,
                    )
                }
            }
        }
    }
}
