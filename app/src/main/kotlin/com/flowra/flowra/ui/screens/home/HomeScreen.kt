package com.flowra.flowra.ui.screens.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.flowra.flowra.ui.motion.FocusRing
import com.flowra.flowra.ui.motion.SkyBackdrop
import com.flowra.flowra.ui.motion.countUp
import com.flowra.flowra.ui.motion.entrance
import com.flowra.flowra.ui.motion.wipeReveal
import com.flowra.flowra.ui.theme.isReducedMotionEnabled
import kotlin.math.roundToInt
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.flowra.flowra.core.util.CurrencyHelper
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.domain.model.Task
import com.flowra.flowra.ui.components.AstryxBadge
import com.flowra.flowra.ui.components.AstryxBanner
import com.flowra.flowra.ui.components.AstryxCard
import com.flowra.flowra.ui.components.AstryxCardVariant
import com.flowra.flowra.ui.components.AstryxStatusDot
import com.flowra.flowra.ui.components.EmptyState
import com.flowra.flowra.ui.components.PermissionBanner
import com.flowra.flowra.ui.components.PrimaryButton
import com.flowra.flowra.ui.components.SectionHeader
import com.flowra.flowra.ui.components.StatCard
import com.flowra.flowra.ui.components.TaskCard
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxSpacing
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import java.util.Locale

@Composable
fun HomeRoute(
    onAddTask: () -> Unit,
    onEditTask: (Int) -> Unit,
    onAddExpense: () -> Unit,
    onOpenFocus: (Int?) -> Unit,
    onOpenStudyLock: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshSilent()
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

    HomeScreen(
        state = state,
        onRefresh = { viewModel.loadData(initial = false) },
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
        onFixAlarm = {
            viewModel.openExactAlarmSettings()
        },
        onOpenStudyLock = onOpenStudyLock,
        onStartTask = viewModel::startTask,
        onCompleteTask = viewModel::completeTask,
        onFocusTask = onOpenFocus,
        onAddTask = onAddTask,
        onAddExpense = onAddExpense,
        onOpenFocus = { onOpenFocus(null) },
        onEditTask = onEditTask,
        onUpdateClick = viewModel::triggerUpdatePrompt,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    onRefresh: () -> Unit,
    onFixNotification: () -> Unit,
    onFixAlarm: () -> Unit,
    onOpenStudyLock: () -> Unit,
    onStartTask: (Int) -> Unit,
    onCompleteTask: (Int) -> Unit,
    onFocusTask: (Int?) -> Unit,
    onAddTask: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenFocus: () -> Unit,
    onEditTask: (Int) -> Unit,
    onUpdateClick: () -> Unit = {},
) {
    val ax = LocalAstryxTheme.current
    val todayTasks = state.taskDashboard.todayTasks

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier
            .fillMaxSize()
            .background(ax.bgBody),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_list"),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            // Editorial Astryx header
            item(key = "header") {
                Box {
                    SkyBackdrop(hour = state.now.hour, modifier = Modifier.matchParentSize())
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 20.dp, top = 14.dp, end = 20.dp, bottom = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = DateTimeHelper.formatDate(state.now).uppercase(),
                                color = ax.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            )
                            AstryxBadge(
                                label = "Offline",
                                tone = AstryxTone.SUCCESS,
                                showStatusDot = true,
                                isCompact = true,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = DateTimeHelper.getGreeting(
                                name = state.settings.userName,
                                now = state.now,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = ax.textPrimary,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.6).sp,
                            modifier = Modifier.wipeReveal(),
                        )
                    }
                }
            }

            // In-app Update Available banner (visible if a newer GitHub Release exists)
            state.availableUpdate?.let { updateInfo ->
                item(key = "update_banner") {
                    AstryxBanner(
                        tone = AstryxTone.ACCENT,
                        icon = Icons.Rounded.SystemUpdate,
                        title = "Flowraa v${updateInfo.version} available",
                        description = "Tap Update to download (${updateInfo.sizeMbLabel}) and install in place.",
                        modifier = Modifier.padding(horizontal = AstryxSpacing.base, vertical = 6.dp),
                        action = {
                            PrimaryButton(
                                label = "Update",
                                onPressed = onUpdateClick,
                            )
                        },
                    )
                }
            }

            // Permission warning banners
            item(key = "permissions") {
                PermissionBanner(
                    showNotificationWarning = !state.permissions.notification,
                    showExactAlarmWarning = !state.permissions.exactAlarm,
                    onFixNotification = onFixNotification,
                    onFixAlarm = onFixAlarm,
                )
            }

            // Streak Banner
            item(key = "streak") {
                Box(Modifier.entrance(1)) {
                    StreakBannerCard(
                        currentStreak = state.taskDashboard.streakStats.currentStreak,
                        bestStreak = state.taskDashboard.streakStats.bestStreak,
                        totalStudyHours = state.taskDashboard.streakStats.totalStudyHours,
                    )
                }
            }

            // Study Lock Shield Card
            item(key = "study_lock_card") {
                Box(Modifier.entrance(2)) {
                    StudyLockDashboardCard(
                        state = state,
                        onClick = onOpenStudyLock,
                    )
                }
            }

            // Next Task Card
            item(key = "next_task") {
                Box(Modifier.entrance(3)) {
                    NextTaskCard(
                        nextTask = state.taskDashboard.nextTask,
                        state = state,
                        onStart = { id -> onStartTask(id) },
                        onComplete = { id -> onCompleteTask(id) },
                        onFocus = { id -> onFocusTask(id) },
                    )
                }
            }

            // Quick Actions row
            item(key = "quick_actions") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .entrance(4)
                        .padding(horizontal = AstryxSpacing.base, vertical = AstryxSpacing.sm),
                    horizontalArrangement = Arrangement.spacedBy(AstryxSpacing.sm),
                ) {
                    QuickActionTile(
                        icon = Icons.Rounded.AddTask,
                        label = "Add Task",
                        tone = AstryxTone.ACCENT,
                        onClick = onAddTask,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Timer,
                        label = "Focus Timer",
                        tone = AstryxTone.BLUE,
                        onClick = onOpenFocus,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.Shield,
                        label = "Study Lock",
                        tone = AstryxTone.PURPLE,
                        onClick = onOpenStudyLock,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                    QuickActionTile(
                        icon = Icons.Rounded.AddCard,
                        label = "Add Expense",
                        tone = AstryxTone.RED,
                        customColor = ax.tone(AstryxTone.ERROR).solid,
                        onClick = onAddExpense,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }

            // Today Stats row
            item(key = "today_stats") {
                val symbol = state.settings.currencySymbol
                val dash = state.taskDashboard
                val expDash = state.expenseDashboard
                val done = countUp(dash.todayCompleted.toDouble()).roundToInt()
                val spentToday = countUp(expDash.todayTotal)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .entrance(5)
                        .padding(horizontal = AstryxSpacing.md),
                ) {
                    StatCard(
                        title = "Tasks Done",
                        value = "$done/${dash.todayTotal}",
                        icon = Icons.Rounded.TaskAlt,
                        color = ax.tone(AstryxTone.SUCCESS).solid,
                        subtitle = if (dash.todayTotal > 0) {
                            "${(dash.todayCompletionRate * 100).toInt()}% complete"
                        } else null,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        leading = {
                            FocusRing(
                                progress = dash.todayCompletionRate.toFloat(),
                                modifier = Modifier.size(40.dp),
                                strokeWidth = 4.dp,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TaskAlt,
                                    contentDescription = null,
                                    tint = ax.tone(AstryxTone.SUCCESS).solid,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        },
                    )
                    StatCard(
                        title = "Today's Spend",
                        value = CurrencyHelper.formatCompact(spentToday, symbol),
                        icon = Icons.Rounded.Payments,
                        color = ax.tone(AstryxTone.ORANGE).solid,
                        subtitle = "Month: ${CurrencyHelper.formatCompact(expDash.monthTotal, symbol)}",
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }

            // Today's Schedule header
            item(key = "today_header") {
                SectionHeader(title = "Today's Schedule")
            }

            if (state.isLoading && todayTasks.isEmpty()) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AstryxSpacing.xxl),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = ax.accent)
                    }
                }
            } else if (todayTasks.isEmpty()) {
                item(key = "empty_tasks") {
                    EmptyState(
                        title = "No tasks today",
                        subtitle = "Tap + to add your first study session",
                        icon = Icons.AutoMirrored.Rounded.EventNote,
                        buttonLabel = "Add Task",
                        onAction = onAddTask,
                    )
                }
            } else {
                itemsIndexed(
                    items = todayTasks,
                    key = { _, task -> task.id ?: task.hashCode() },
                ) { index, task ->
                    TaskCard(
                        task = task,
                        modifier = Modifier.entrance(index),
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

@Composable
private fun StreakBannerCard(
    currentStreak: Int,
    bestStreak: Int,
    totalStudyHours: Double,
) {
    val ax = LocalAstryxTheme.current
    val tone = if (currentStreak > 0) AstryxTone.ORANGE else AstryxTone.ACCENT
    val tc = ax.tone(tone)
    // A small flame flicker while the streak is alive
    val flame: State<Float> = if (currentStreak > 0 && !isReducedMotionEnabled()) {
        rememberInfiniteTransition(label = "flame").animateFloat(
            initialValue = 0.92f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
            label = "flameScale",
        )
    } else {
        remember { mutableFloatStateOf(1f) }
    }

    AstryxCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AstryxSpacing.base, vertical = 6.dp),
        contentPadding = PaddingValues(14.dp),
        variant = if (currentStreak > 0) AstryxCardVariant.TINTED else AstryxCardVariant.DEFAULT_CARD,
        tone = tone,
        elevation = AstryxElevation.LOW,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(tc.muted, RoundedCornerShape(AstryxRadius.element))
                    .border(1.dp, tc.border, RoundedCornerShape(AstryxRadius.element)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (currentStreak > 0) {
                        Icons.Rounded.LocalFireDepartment
                    } else {
                        Icons.Rounded.Bolt
                    },
                    contentDescription = null,
                    tint = tc.icon,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = flame.value
                            scaleY = flame.value
                            transformOrigin = TransformOrigin(0.5f, 1f)
                        },
                )
            }
            Spacer(modifier = Modifier.width(AstryxSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (currentStreak > 0) {
                        "$currentStreak Day Study Streak! 🔥"
                    } else {
                        "Ignite Your Study Streak"
                    },
                    color = ax.textPrimary,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (currentStreak > 0) {
                        "Best: $bestStreak days • ${String.format(Locale.US, "%.1f", totalStudyHours)}h studied"
                    } else {
                        "Complete your scheduled tasks to build consistency"
                    },
                    color = ax.textSecondary,
                    fontSize = 12.sp,
                )
            }
            if (currentStreak > 0) {
                AstryxBadge(
                    label = "${String.format(Locale.US, "%.0f", totalStudyHours)}h",
                    tone = AstryxTone.ORANGE,
                    isCompact = true,
                )
            }
        }
    }
}

@Composable
private fun StudyLockDashboardCard(
    state: HomeUiState,
    onClick: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val lockState = state.studyLockLiveState
    val isLockActive = lockState.isActive
    val masterEnabled = state.settings.studyLockMasterEnabled
    val blockedCount = state.blockedAppsCount
    val remainingSecs = lockState.remainingSeconds.coerceAtLeast(0L)
    val hours = remainingSecs / 3600L
    val minutes = (remainingSecs % 3600L) / 60L
    val seconds = remainingSecs % 60L
    val timeStr = if (hours > 0L) {
        String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    val tone = if (isLockActive) AstryxTone.PURPLE else AstryxTone.ACCENT
    val tc = ax.tone(tone)

    AstryxCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AstryxSpacing.base, vertical = 6.dp),
        contentPadding = PaddingValues(14.dp),
        variant = if (isLockActive) AstryxCardVariant.TINTED else AstryxCardVariant.DEFAULT_CARD,
        tone = tone,
        elevation = AstryxElevation.LOW,
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(tc.muted, RoundedCornerShape(AstryxRadius.element))
                    .border(1.dp, tc.border, RoundedCornerShape(AstryxRadius.element)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isLockActive) Icons.Rounded.LockClock else Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = tc.icon,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(modifier = Modifier.width(AstryxSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isLockActive) {
                            "Study Lock Active"
                        } else {
                            "Study Lock Distraction Shield"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = ax.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    if (isLockActive) {
                        Spacer(modifier = Modifier.width(6.dp))
                        AstryxStatusDot(tone = AstryxTone.ERROR, isPulsing = true)
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isLockActive) {
                        "Blocking distractions for: ${lockState.taskTitle}"
                    } else {
                        "Block distracting apps during study sessions"
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = ax.textSecondary,
                    fontSize = 12.sp,
                )
            }
            Spacer(modifier = Modifier.width(AstryxSpacing.xs))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = ax.iconSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.height(AstryxSpacing.md))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AstryxBadge(
                label = if (masterEnabled) "Shield Active" else "Shield Paused",
                tone = if (masterEnabled) AstryxTone.SUCCESS else AstryxTone.NEUTRAL,
                icon = if (masterEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.PauseCircle,
                isCompact = true,
            )
            Spacer(modifier = Modifier.width(AstryxSpacing.sm))
            AstryxBadge(
                label = "$blockedCount apps locked",
                tone = AstryxTone.ACCENT,
                isCompact = true,
            )
            Spacer(modifier = Modifier.weight(1f))
            if (isLockActive) {
                Text(
                    text = timeStr,
                    color = tc.text,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                )
            } else {
                Text(
                    text = "Manage →",
                    color = ax.accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun NextTaskCard(
    nextTask: Task?,
    state: HomeUiState,
    onStart: (Int) -> Unit,
    onComplete: (Int) -> Unit,
    onFocus: (Int?) -> Unit,
) {
    val ax = LocalAstryxTheme.current

    if (nextTask == null) {
        val successColors = ax.tone(AstryxTone.SUCCESS)
        AstryxCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AstryxSpacing.base, vertical = 6.dp),
            contentPadding = PaddingValues(18.dp),
            elevation = AstryxElevation.LOW,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(successColors.muted, RoundedCornerShape(AstryxRadius.element))
                        .border(1.dp, successColors.border, RoundedCornerShape(AstryxRadius.element)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = successColors.icon,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(modifier = Modifier.width(AstryxSpacing.base))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "All caught up!",
                        color = ax.textPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "No upcoming tasks for now",
                        color = ax.textSecondary,
                        fontSize = 13.sp,
                    )
                }
            }
        }
        return
    }

    val countdown = DateTimeHelper.getCountdown(nextTask.startDateTime, state.now)
    val isRunning = nextTask.isRunning
    val tone = if (isRunning) AstryxTone.INFO else AstryxTone.ACCENT
    val tc = ax.tone(tone)

    AstryxCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = AstryxSpacing.base, vertical = AstryxSpacing.sm),
        contentPadding = PaddingValues(AstryxSpacing.lg),
        elevation = AstryxElevation.MED,
        customBorderColor = tc.border,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AstryxBadge(
                label = if (isRunning) "LIVE NOW" else "NEXT UP",
                tone = tone,
                showStatusDot = true,
                isPulsing = isRunning,
                isCompact = true,
            )
            Text(
                text = countdown,
                color = tc.text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(modifier = Modifier.height(AstryxSpacing.md))
        Text(
            text = nextTask.title,
            color = ax.textPrimary,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.AccessTime,
                contentDescription = null,
                tint = ax.iconSecondary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "${nextTask.startTime} – ${nextTask.endTime}",
                color = ax.textSecondary,
                fontSize = 13.5.sp,
            )
            if (!nextTask.subject.isNullOrEmpty()) {
                Spacer(modifier = Modifier.width(AstryxSpacing.sm))
                AstryxBadge(
                    label = nextTask.subject,
                    tone = AstryxTone.NEUTRAL,
                    isCompact = true,
                )
            }
        }
        Spacer(modifier = Modifier.height(AstryxSpacing.base))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (nextTask.isUpcoming && nextTask.id != null) {
                PrimaryButton(
                    label = "Start Now",
                    icon = Icons.Rounded.PlayArrow,
                    fillMaxWidth = false,
                    onPressed = { onStart(nextTask.id) },
                    modifier = Modifier.weight(1f),
                )
            } else if (nextTask.isRunning && nextTask.id != null) {
                PrimaryButton(
                    label = "Mark Complete",
                    icon = Icons.Rounded.Check,
                    color = ax.tone(AstryxTone.SUCCESS).solid,
                    onPressed = { onComplete(nextTask.id) },
                    modifier = Modifier.weight(1f),
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.width(AstryxSpacing.sm))
            AstryxCard(
                contentPadding = PaddingValues(10.dp),
                variant = AstryxCardVariant.MUTED,
                cornerRadius = AstryxRadius.element,
                onClick = { onFocus(nextTask.id) },
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = "Focus on Task",
                    tint = ax.accent,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    tone: AstryxTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    customColor: Color? = null,
) {
    val ax = LocalAstryxTheme.current
    val tc = ax.tone(tone)
    val iconColor = customColor ?: tc.icon

    AstryxCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
        elevation = AstryxElevation.LOW,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(tc.muted, RoundedCornerShape(AstryxRadius.element)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(modifier = Modifier.height(AstryxSpacing.sm))
            Text(
                text = label,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = ax.textPrimary,
                fontSize = 12.sp,
                lineHeight = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
