package com.flowra.flowra.ui.screens.studylock

import com.flowra.flowra.ui.motion.FocusRing
import com.flowra.flowra.ui.motion.liveBorder
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SecurityUpdateWarning
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.flowra.flowra.core.util.DateTimeHelper
import com.flowra.flowra.domain.model.BlockedApp
import com.flowra.flowra.domain.model.StudyLockAttempt
import com.flowra.flowra.domain.model.StudyLockSession
import com.flowra.flowra.ui.components.AstryxBadge
import com.flowra.flowra.ui.components.AstryxBanner
import com.flowra.flowra.ui.components.AstryxButton
import com.flowra.flowra.ui.components.AstryxButtonSize
import com.flowra.flowra.ui.components.AstryxButtonVariant
import com.flowra.flowra.ui.components.AstryxCard
import com.flowra.flowra.ui.components.AstryxCardVariant
import com.flowra.flowra.ui.components.AstryxDivider
import com.flowra.flowra.ui.components.AstryxItem
import com.flowra.flowra.ui.components.AstryxSegment
import com.flowra.flowra.ui.components.AstryxSegmentedControl
import com.flowra.flowra.ui.components.CelebrationDialog
import com.flowra.flowra.ui.components.EmptyState
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxSpacing
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import kotlinx.coroutines.launch

@Composable
fun StudyLockRoute(
    onBack: () -> Unit,
    viewModel: StudyLockViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        viewModel.onResume()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    StudyLockScreen(
        state = state,
        onBack = onBack,
        onRefresh = viewModel::refreshAll,
        onToggleMaster = viewModel::setMasterEnabled,
        onStartStudyLock = viewModel::startStudyLock,
        onEndSessionEarly = viewModel::endSessionEarly,
        onDismissCelebration = viewModel::dismissCelebration,
        onOpenAppInfo = viewModel::openAppInfoSettings,
        onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.openNotificationSettings()
            }
        },
        onOpenExactAlarm = viewModel::openExactAlarmSettings,
        onOpenUsageAccess = viewModel::openUsageAccessSettings,
        onOpenOverlay = viewModel::openOverlayPermissionSettings,
        onOpenBatteryOptimization = viewModel::openBatteryOptimizationSettings,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onToggleAppBlocked = viewModel::toggleAppBlocked,
        onRemoveBlockedApp = viewModel::removeBlockedApp,
        onAddBlockedApp = viewModel::addBlockedApp,
        onResetDefaultApps = viewModel::resetDefaultBlockedApps,
        onLoadInstalledApps = viewModel::loadInstalledApps,
        onToggleSessionExpanded = viewModel::toggleSessionExpanded,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyLockScreen(
    state: StudyLockUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleMaster: (Boolean) -> Unit,
    onStartStudyLock: (String, Int) -> Unit,
    onEndSessionEarly: () -> Unit,
    onDismissCelebration: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarm: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenBatteryOptimization: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleAppBlocked: (Int, Boolean) -> Unit,
    onRemoveBlockedApp: (Int) -> Unit,
    onAddBlockedApp: (String, String) -> Unit,
    onResetDefaultApps: () -> Unit,
    onLoadInstalledApps: () -> Unit,
    onToggleSessionExpanded: (Int) -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()

    var showStartSheet by remember { mutableStateOf(false) }
    var showAddAppSheet by remember { mutableStateOf(false) }
    var showEndEarlyDialog by remember { mutableStateOf(false) }
    var showUsageDisclosure by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ax.bgBody,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LockClock,
                                contentDescription = null,
                                modifier = Modifier.size(22.dp),
                                tint = ax.iconPrimary,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Study Lock",
                                fontWeight = FontWeight.Bold,
                                color = ax.textPrimary,
                            )
                        }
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
                        IconButton(onClick = onRefresh) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh Status",
                                tint = ax.iconPrimary,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ax.bgBody,
                        titleContentColor = ax.textPrimary,
                    ),
                )
                AstryxSegmentedControl(
                    value = pagerState.currentPage,
                    onChanged = { idx ->
                        scope.launch { pagerState.animateScrollToPage(idx) }
                    },
                    segments = listOf(
                        AstryxSegment(value = 0, label = "Status", icon = Icons.Rounded.Dashboard),
                        AstryxSegment(value = 1, label = "Blocked", icon = Icons.Rounded.Block),
                        AstryxSegment(value = 2, label = "History", icon = Icons.Rounded.History),
                    ),
                    modifier = Modifier.padding(
                        start = AstryxSpacing.base,
                        end = AstryxSpacing.base,
                        bottom = AstryxSpacing.sm,
                    ),
                )
            }
        },
        floatingActionButton = {
            if (!state.liveState.isActive && state.masterEnabled) {
                ExtendedFloatingActionButton(
                    onClick = { showStartSheet = true },
                    icon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null) },
                    text = { Text("Start Study Lock") },
                    containerColor = ax.accent,
                    contentColor = ax.onAccent,
                )
            }
        },
    ) { innerPadding ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) { page ->
            when (page) {
                0 -> StudyLockStatusTab(
                    state = state,
                    onToggleMaster = onToggleMaster,
                    onRequestEndEarly = { showEndEarlyDialog = true },
                    onOpenAppInfo = onOpenAppInfo,
                    onRequestNotificationPermission = onRequestNotificationPermission,
                    onOpenExactAlarm = onOpenExactAlarm,
                    onOpenUsageAccess = { showUsageDisclosure = true },
                    onOpenOverlay = onOpenOverlay,
                    onOpenBatteryOptimization = onOpenBatteryOptimization,
                )

                1 -> StudyLockBlockedAppsTab(
                    state = state,
                    onSearchQueryChange = onSearchQueryChange,
                    onOpenAddApp = {
                        onLoadInstalledApps()
                        showAddAppSheet = true
                    },
                    onToggleAppBlocked = onToggleAppBlocked,
                    onRemoveBlockedApp = onRemoveBlockedApp,
                    onResetDefaults = onResetDefaultApps,
                )

                else -> StudyLockHistoryTab(
                    history = state.sessionHistory,
                    expandedSessionId = state.expandedSessionId,
                    sessionAttempts = state.sessionAttempts,
                    onToggleSessionExpanded = onToggleSessionExpanded,
                )
            }
        }
    }

    if (showEndEarlyDialog) {
        AlertDialog(
            onDismissRequest = { showEndEarlyDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            title = { Text("End Study Session Early?") },
            text = {
                Text("Are you sure you want to stop Study Lock now? Distraction blocking will be deactivated immediately.")
            },
            dismissButton = {
                TextButton(onClick = { showEndEarlyDialog = false }) { Text("Keep Focusing") }
            },
            confirmButton = {
                AstryxButton(
                    label = "End Session",
                    variant = AstryxButtonVariant.DESTRUCTIVE,
                    size = AstryxButtonSize.SM,
                    onClick = {
                        showEndEarlyDialog = false
                        onEndSessionEarly()
                    },
                )
            },
        )
    }

    if (showUsageDisclosure) {
        AlertDialog(
            onDismissRequest = { showUsageDisclosure = false },
            title = { Text("Allow Usage Access?") },
            text = {
                Text(
                    "While a Study Lock is running, Flowraa checks which app is on screen so it can " +
                        "block the apps you chose. It records the name and time of blocked attempts. " +
                        "This stays on your phone and is never sent anywhere.",
                )
            },
            dismissButton = {
                TextButton(onClick = { showUsageDisclosure = false }) { Text("Not now") }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUsageDisclosure = false
                        onOpenUsageAccess()
                    },
                ) { Text("Continue") }
            },
        )
    }

    if (showStartSheet) {
        StartStudyLockBottomSheet(
            isFullBlockerReady = state.permissions.isFullBlockerReady,
            onDismiss = { showStartSheet = false },
            onStart = { title, duration ->
                showStartSheet = false
                onStartStudyLock(title, duration)
                scope.launch { pagerState.animateScrollToPage(0) }
            },
        )
    }

    if (showAddAppSheet) {
        SelectAppToBlockBottomSheet(
            state = state,
            onDismiss = { showAddAppSheet = false },
            onAddApp = { pkg, name -> onAddBlockedApp(pkg, name) },
        )
    }

    state.celebration?.let { celebration ->
        CelebrationDialog(
            title = celebration.title,
            subtitle = celebration.subtitle,
            durationMinutes = celebration.durationMinutes,
            blockedAttempts = celebration.blockedAttempts,
            onDismiss = onDismissCelebration,
            onConfirm = onDismissCelebration,
        )
    }
}

@Composable
private fun StudyLockStatusTab(
    state: StudyLockUiState,
    onToggleMaster: (Boolean) -> Unit,
    onRequestEndEarly: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarm: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenBatteryOptimization: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val perms = state.permissions
    val isFullBlocker = perms.isFullBlockerReady
    val warnColors = ax.tone(AstryxTone.WARNING)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("studylock_status_list"),
        contentPadding = PaddingValues(
            start = AstryxSpacing.base,
            top = AstryxSpacing.sm,
            end = AstryxSpacing.base,
            bottom = 100.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(AstryxSpacing.md),
    ) {
        // Master Toggle Card
        item(key = "master_toggle") {
            val tc = ax.tone(if (state.masterEnabled) AstryxTone.ACCENT else AstryxTone.NEUTRAL)
            AstryxCard(
                variant = if (state.masterEnabled) AstryxCardVariant.TINTED else AstryxCardVariant.DEFAULT_CARD,
                tone = AstryxTone.ACCENT,
                elevation = AstryxElevation.LOW,
                contentPadding = PaddingValues(horizontal = AstryxSpacing.base, vertical = AstryxSpacing.md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                if (state.masterEnabled) ax.accent else ax.neutralFill,
                                RoundedCornerShape(AstryxRadius.element),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (state.masterEnabled) ax.onAccent else ax.iconSecondary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Study Lock Shield",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ax.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (state.masterEnabled) {
                                "Active — Distraction blocker ready"
                            } else {
                                "Disabled — Tasks will not block apps"
                            },
                            fontSize = 12.sp,
                            color = if (state.masterEnabled) tc.text else ax.textSecondary,
                        )
                    }
                    Switch(
                        checked = state.masterEnabled,
                        onCheckedChange = onToggleMaster,
                    )
                }
            }
        }

        // Enforcement mode banner
        item(key = "enforcement_mode") {
            AstryxBanner(
                tone = if (isFullBlocker) AstryxTone.SUCCESS else AstryxTone.ACCENT,
                icon = if (isFullBlocker) Icons.Rounded.VerifiedUser else Icons.Rounded.Timer,
                title = if (isFullBlocker) {
                    "Full Distraction Blocker Mode"
                } else {
                    "Self-Discipline / Focus Timer Mode"
                },
                description = if (isFullBlocker) {
                    "Active & Guarding: Distracting apps on your blocked list will be prevented from opening."
                } else {
                    "Focus timer, statistics, and reminders work offline. Sideloaded APK protections restrict automatic app blocking until granted below."
                },
            )
        }

        // Active Lock Card
        if (state.liveState.isActive) {
            item(key = "active_lock_card") {
                val live = state.liveState
                val totalSec = live.remainingSeconds.coerceAtLeast(0L)
                val hours = totalSec / 3600L
                val minutes = (totalSec % 3600L) / 60L
                val seconds = totalSec % 60L
                val timeStr = if (hours > 0L) {
                    "%02d:%02d:%02d".format(hours, minutes, seconds)
                } else {
                    "%02d:%02d".format(minutes, seconds)
                }
                val durationLabel = if (live.durationMinutes >= 60 && live.durationMinutes % 60 == 0) {
                    "${live.durationMinutes / 60}h Session"
                } else if (live.durationMinutes >= 60) {
                    "${live.durationMinutes / 60}h ${live.durationMinutes % 60}m"
                } else {
                    "${live.durationMinutes}m Session"
                }
                val progress = if (live.durationMinutes > 0) {
                    (1f - totalSec.toFloat() / (live.durationMinutes * 60f)).coerceIn(0f, 1f)
                } else {
                    0f
                }

                AstryxCard(
                    modifier = Modifier.liveBorder(true, ax.accent),
                    variant = AstryxCardVariant.TINTED,
                    tone = AstryxTone.PURPLE,
                    elevation = AstryxElevation.HIGH,
                    contentPadding = PaddingValues(AstryxSpacing.xl),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AstryxBadge(
                                label = if (isFullBlocker) "BLOCKING ACTIVE" else "SELF-DISCIPLINE",
                                tone = if (isFullBlocker) AstryxTone.SUCCESS else AstryxTone.WARNING,
                                showStatusDot = true,
                                isPulsing = true,
                                isCompact = true,
                            )
                            AstryxBadge(
                                label = durationLabel,
                                tone = AstryxTone.NEUTRAL,
                                isCompact = true,
                            )
                        }
                        Spacer(modifier = Modifier.height(AstryxSpacing.base))
                        Text(
                            text = live.taskTitle,
                            textAlign = TextAlign.Center,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = ax.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(AstryxSpacing.xl))
                        FocusRing(
                            progress = progress,
                            running = true,
                            modifier = Modifier.size(156.dp),
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = timeStr,
                                    fontSize = if (hours > 0L) 26.sp else 34.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ax.textPrimary,
                                    letterSpacing = (-0.5).sp,
                                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "REMAINING",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = ax.textSecondary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(AstryxSpacing.lg))
                        AstryxBadge(
                            label = if (isFullBlocker) {
                                "Blocked App Attempts: ${live.blockedAttempts}"
                            } else {
                                "Self-Discipline Mode: Focus timer active"
                            },
                            tone = AstryxTone.WARNING,
                            icon = Icons.Rounded.Shield,
                        )
                        Spacer(modifier = Modifier.height(AstryxSpacing.lg))
                        AstryxButton(
                            label = "End Study Session Early",
                            icon = Icons.Rounded.StopCircle,
                            variant = AstryxButtonVariant.DESTRUCTIVE,
                            fillMaxWidth = true,
                            onClick = onRequestEndEarly,
                        )
                    }
                }
            }
        }

        // Android 13+ Restricted Settings Guidance
        if (!isFullBlocker) {
            item(key = "restricted_settings_guide") {
                AstryxBanner(
                    tone = AstryxTone.WARNING,
                    icon = Icons.Rounded.SecurityUpdateWarning,
                    title = "Seeing \"App was denied access\"?",
                    description = "Android 13–16 locks Usage Access & Display Over Other Apps for apps installed outside Google Play. Follow these one-time steps to unlock them, or use Self-Discipline Mode.",
                    isCollapsible = true,
                    initiallyExpanded = true,
                    body = {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "How to allow access on Android 13–16:",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ax.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(AstryxSpacing.sm))
                            StepGuideRow("1", "Tap \"Usage Access\" or \"Display Over Other Apps\" below once so Android shows \"App was denied access\", then tap Close.")
                            StepGuideRow("2", "Tap the \"Open Flowraa App Info\" button below.")
                            StepGuideRow("3", "Tap the 3 dots (⋮) in the top-right corner (on Xiaomi/POCO, scroll to the bottom) and select \"Allow restricted settings\". Confirm with your PIN/fingerprint.")
                            StepGuideRow("4", "Return here and turn on both \"Usage Access\" and \"Display Over Other Apps\".")
                            Spacer(modifier = Modifier.height(10.dp))
                            AstryxCard(
                                variant = AstryxCardVariant.MUTED,
                                contentPadding = PaddingValues(10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.Top) {
                                    Icon(
                                        imageVector = Icons.Rounded.Info,
                                        contentDescription = null,
                                        tint = warnColors.icon,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Why this happens: Android enforces Restricted Settings on every APK installed from a browser or file manager — no app can skip it. If the 3-dot option is missing, Force Stop Flowraa, trigger \"App was denied access\" once more, or continue in Self-Discipline Mode.",
                                        fontSize = 11.5.sp,
                                        color = ax.textSecondary,
                                        lineHeight = 16.sp,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(AstryxSpacing.md))
                            AstryxButton(
                                label = "Open Flowraa App Info",
                                icon = Icons.Rounded.SettingsApplications,
                                fillMaxWidth = true,
                                customColor = warnColors.solid,
                                onClick = onOpenAppInfo,
                            )
                        }
                    },
                )
            }
        }

        // Privacy banner
        item(key = "privacy_banner") {
            AstryxBanner(
                tone = AstryxTone.TEAL,
                icon = Icons.Rounded.PrivacyTip,
                title = "100% Offline & Private",
                description = "Study Lock works completely on your device. It never reads your messages, browsing history, passwords, or personal app data.",
            )
        }

        // Permission Health Status section
        item(key = "permissions_section") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Permission Health Status",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ax.textPrimary,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Ensure permissions are granted for reliable distraction blocking:",
                    fontSize = 12.5.sp,
                    color = ax.textSecondary,
                )
                Spacer(modifier = Modifier.height(AstryxSpacing.md))

                AstryxCard(
                    contentPadding = PaddingValues(0.dp),
                    elevation = AstryxElevation.LOW,
                ) {
                    PermissionRow(
                        title = "Notifications",
                        subtitle = "Alerts you when scheduled sessions begin & displays countdown",
                        isGranted = perms.notification,
                        onTap = onRequestNotificationPermission,
                        icon = Icons.Rounded.NotificationsActive,
                    )
                    AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                    PermissionRow(
                        title = "Exact Alarms",
                        subtitle = "Required on Android 12+ to trigger prompts at exact minutes",
                        isGranted = perms.exactAlarm,
                        onTap = onOpenExactAlarm,
                        icon = Icons.Rounded.Alarm,
                    )
                    AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                    PermissionRow(
                        title = "Usage Access",
                        subtitle = "Sees which app is on screen during a Study Lock (Android 13–16: unlock restricted settings first)",
                        isGranted = perms.usageAccess,
                        onTap = onOpenUsageAccess,
                        icon = Icons.Rounded.DataUsage,
                    )
                    AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                    PermissionRow(
                        title = "Display Over Other Apps",
                        subtitle = "Shows the focus shield over blocked apps (Android 15–16: unlock restricted settings first)",
                        isGranted = perms.overlay,
                        onTap = onOpenOverlay,
                        icon = Icons.Rounded.Layers,
                    )
                    AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                    PermissionRow(
                        title = "Battery Optimization Exemption",
                        subtitle = "Prevents battery saver from stopping offline session monitoring",
                        isGranted = perms.batteryOptimization,
                        onTap = onOpenBatteryOptimization,
                        icon = Icons.Rounded.BatteryChargingFull,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudyLockBlockedAppsTab(
    state: StudyLockUiState,
    onSearchQueryChange: (String) -> Unit,
    onOpenAddApp: () -> Unit,
    onToggleAppBlocked: (Int, Boolean) -> Unit,
    onRemoveBlockedApp: (Int) -> Unit,
    onResetDefaults: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val filtered = state.filteredBlockedApps
    val errColor = ax.tone(AstryxTone.ERROR).solid

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AstryxSpacing.base),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                placeholder = { Text("Search blocked apps...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (state.searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                        }
                    }
                } else {
                    null
                },
                shape = RoundedCornerShape(AstryxRadius.element),
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(AstryxSpacing.sm))
            AstryxButton(
                label = "Add App",
                icon = Icons.Rounded.Add,
                size = AstryxButtonSize.MD,
                onClick = onOpenAddApp,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AstryxSpacing.base),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AstryxBadge(
                label = "${state.activeBlockedApps.size} of ${state.blockedApps.size} blocked",
                tone = AstryxTone.ACCENT,
                isCompact = true,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Auto-blocking",
                    fontSize = 11.5.sp,
                    color = ax.textSecondary,
                )
                TextButton(onClick = onResetDefaults) {
                    Text("Reset Defaults", fontSize = 11.5.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(AstryxSpacing.xs))

        if (filtered.isEmpty()) {
            EmptyState(
                title = if (state.searchQuery.isEmpty()) "No blocked apps configured" else "No matching apps",
                subtitle = if (state.searchQuery.isEmpty()) {
                    "Tap Add App to shield distracting applications"
                } else {
                    "No apps match \"${state.searchQuery}\""
                },
                icon = Icons.Rounded.Apps,
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("studylock_blocked_list"),
                contentPadding = PaddingValues(
                    start = AstryxSpacing.base,
                    top = AstryxSpacing.xs,
                    end = AstryxSpacing.base,
                    bottom = 100.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(AstryxSpacing.sm),
            ) {
                items(filtered, key = { app -> app.id ?: app.packageName.hashCode() }) { app ->
                    BlockedAppRowCard(
                        app = app,
                        errColor = errColor,
                        onToggle = { checked -> app.id?.let { onToggleAppBlocked(it, checked) } },
                        onDelete = { app.id?.let(onRemoveBlockedApp) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockedAppRowCard(
    app: BlockedApp,
    errColor: androidx.compose.ui.graphics.Color,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    AstryxCard(
        contentPadding = PaddingValues(horizontal = AstryxSpacing.md, vertical = AstryxSpacing.sm),
        customBorderColor = if (app.isBlocked) ax.accent.copy(alpha = 0.30f) else null,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        if (app.isBlocked) ax.accentMuted else ax.neutralFill,
                        RoundedCornerShape(AstryxRadius.element),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Android,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (app.isBlocked) ax.accent else ax.iconSecondary,
                )
            }
            Spacer(modifier = Modifier.width(AstryxSpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.appName,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                    color = if (app.isBlocked) ax.textPrimary else ax.textSecondary,
                )
                Text(
                    text = app.packageName,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 11.sp,
                    color = ax.textSecondary,
                )
            }
            Switch(
                checked = app.isBlocked,
                onCheckedChange = onToggle,
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove ${app.appName}",
                    tint = errColor,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudyLockHistoryTab(
    history: List<StudyLockSession>,
    expandedSessionId: Int?,
    sessionAttempts: Map<Int, List<StudyLockAttempt>>,
    onToggleSessionExpanded: (Int) -> Unit,
) {
    val ax = LocalAstryxTheme.current
    if (history.isEmpty()) {
        EmptyState(
            title = "No Study Lock Sessions Yet",
            subtitle = "Sessions started via schedule or manually will appear here.",
            icon = Icons.Rounded.History,
        )
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("studylock_history_list"),
        contentPadding = PaddingValues(
            start = AstryxSpacing.base,
            top = AstryxSpacing.base,
            end = AstryxSpacing.base,
            bottom = 100.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(history, key = { s -> s.id ?: s.startTime.hashCode() }) { session ->
            val sessionId = session.id
            val isExpanded = sessionId != null && expandedSessionId == sessionId
            val attempts = sessionId?.let { sessionAttempts[it] }.orEmpty()
            val (statusLabel, tone, statusIcon) = when (session.status) {
                "completed" -> Triple("Completed", AstryxTone.SUCCESS, Icons.Rounded.CheckCircle)
                "skipped" -> Triple("Skipped", AstryxTone.WARNING, Icons.Rounded.SkipNext)
                "missed" -> Triple("Missed", AstryxTone.ERROR, Icons.Rounded.Cancel)
                "ended_early" -> Triple("Ended Early", AstryxTone.ORANGE, Icons.Rounded.StopCircle)
                else -> Triple("Active", AstryxTone.ACCENT, Icons.Rounded.PlayArrow)
            }

            AstryxCard(
                contentPadding = PaddingValues(AstryxSpacing.base),
                elevation = AstryxElevation.LOW,
                onClick = if (sessionId != null) {
                    { onToggleSessionExpanded(sessionId) }
                } else {
                    null
                },
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = session.taskTitle,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ax.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(AstryxSpacing.sm))
                        AstryxBadge(
                            label = statusLabel,
                            tone = tone,
                            icon = statusIcon,
                            isCompact = true,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = DateTimeHelper.formatSessionTimestamp(session.startTime),
                        fontSize = 12.sp,
                        color = ax.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(AstryxSpacing.md))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AstryxBadge(
                            label = "Planned: ${session.plannedDurationMinutes}m",
                            tone = AstryxTone.NEUTRAL,
                            icon = Icons.Rounded.Timer,
                            isCompact = true,
                        )
                        AstryxBadge(
                            label = "Focused: ${session.actualDurationMinutes}m",
                            tone = AstryxTone.NEUTRAL,
                            icon = Icons.Rounded.HourglassBottom,
                            isCompact = true,
                        )
                        AstryxBadge(
                            label = "Blocked: ${session.blockedAttemptsCount}",
                            tone = if (session.blockedAttemptsCount > 0) AstryxTone.WARNING else AstryxTone.NEUTRAL,
                            icon = Icons.Rounded.Shield,
                            isCompact = true,
                        )
                    }

                    if (isExpanded) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AstryxDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Attempt Logs",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = ax.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (attempts.isEmpty()) {
                            Text(
                                text = "No distraction attempts recorded for this session.",
                                fontSize = 11.5.sp,
                                color = ax.textSecondary,
                            )
                        } else {
                            attempts.forEach { attempt ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = attempt.appName ?: attempt.packageName,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = ax.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = DateTimeHelper.formatSessionTimestamp(attempt.timestamp),
                                        fontSize = 11.sp,
                                        color = ax.textSecondary,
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

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    onTap: () -> Unit,
    icon: ImageVector,
) {
    val ax = LocalAstryxTheme.current
    val successColor = ax.tone(AstryxTone.SUCCESS).solid
    val warnColor = ax.tone(AstryxTone.WARNING).solid

    AstryxItem(
        icon = icon,
        iconColor = if (isGranted) successColor else warnColor,
        title = title,
        subtitle = subtitle,
        onClick = if (isGranted) null else onTap,
        trailing = {
            if (isGranted) {
                AstryxBadge(
                    label = "Allowed",
                    tone = AstryxTone.SUCCESS,
                    icon = Icons.Rounded.CheckCircle,
                    isCompact = true,
                )
            } else {
                AstryxButton(
                    label = "Enable",
                    size = AstryxButtonSize.SM,
                    variant = AstryxButtonVariant.SECONDARY,
                    customColor = warnColor,
                    onClick = onTap,
                )
            }
        },
    )
}

@Composable
private fun StepGuideRow(step: String, text: String) {
    val ax = LocalAstryxTheme.current
    val warnColors = ax.tone(AstryxTone.WARNING)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(warnColors.solid, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = step,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = warnColors.onSolid,
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 12.sp,
            color = ax.textPrimary,
            lineHeight = 16.sp,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun StartStudyLockBottomSheet(
    isFullBlockerReady: Boolean,
    onDismiss: () -> Unit,
    onStart: (String, Int) -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("Deep Focus Session") }
    var selectedDuration by remember { mutableIntStateOf(25) }
    var isCustomSelected by remember { mutableStateOf(false) }
    var customHoursText by remember { mutableStateOf("0") }
    var customMinutesText by remember { mutableStateOf("35") }

    val parsedHours = customHoursText.trim().toIntOrNull() ?: 0
    val parsedMinutes = customMinutesText.trim().toIntOrNull() ?: 0
    val customTotalMinutes = (parsedHours.coerceAtLeast(0) * 60) + parsedMinutes.coerceAtLeast(0)
    val isCustomValid = customTotalMinutes in 1..720
    val effectiveDuration = if (isCustomSelected) customTotalMinutes else selectedDuration
    val canStart = !isCustomSelected || isCustomValid
    val durationPreview = when {
        effectiveDuration >= 60 && effectiveDuration % 60 == 0 -> "${effectiveDuration / 60}h"
        effectiveDuration >= 60 -> "${effectiveDuration / 60}h ${effectiveDuration % 60}m"
        else -> "$effectiveDuration min"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ax.bgCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.LockClock, contentDescription = null, tint = ax.accent)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Start Study Lock",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = ax.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (canStart) {
                    AstryxBadge(
                        label = durationPreview,
                        tone = AstryxTone.ACCENT,
                        isCompact = true,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("Session Focus Title") },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(AstryxRadius.element),
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Choose Duration",
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = ax.textSecondary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listOf(15, 25, 45, 60, 90).forEach { mins ->
                    val isSelected = !isCustomSelected && selectedDuration == mins
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            isCustomSelected = false
                            selectedDuration = mins
                        },
                        label = {
                            Text(
                                text = "${mins}m",
                                color = if (isSelected) ax.accent else ax.textPrimary,
                                fontWeight = FontWeight.Bold,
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
                FilterChip(
                    selected = isCustomSelected,
                    onClick = { isCustomSelected = true },
                    label = {
                        Text(
                            text = "Custom",
                            color = if (isCustomSelected) ax.accent else ax.textPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ax.accentMuted,
                        selectedLabelColor = ax.accent,
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isCustomSelected) ax.accent else ax.border,
                    ),
                )
            }
            if (isCustomSelected) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = customHoursText,
                        onValueChange = { raw ->
                            if (raw.length <= 2 && raw.all(Char::isDigit)) customHoursText = raw
                        },
                        singleLine = true,
                        label = { Text("Hours") },
                        placeholder = { Text("0") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(AstryxRadius.element),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studylock_custom_hours"),
                    )
                    OutlinedTextField(
                        value = customMinutesText,
                        onValueChange = { raw ->
                            if (raw.length <= 3 && raw.all(Char::isDigit)) customMinutesText = raw
                        },
                        singleLine = true,
                        label = { Text("Minutes") },
                        placeholder = { Text("30") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(AstryxRadius.element),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studylock_custom_minutes"),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isCustomValid) {
                        "Set custom duration: $durationPreview ($customTotalMinutes min)"
                    } else {
                        "Enter a duration between 1 minute and 12 hours (720 min)."
                    },
                    fontSize = 12.sp,
                    color = if (isCustomValid) ax.textSecondary else ax.tone(AstryxTone.ERROR).text,
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            if (!isFullBlockerReady) {
                AstryxBanner(
                    tone = AstryxTone.WARNING,
                    icon = Icons.Rounded.Info,
                    title = "Self-Discipline Mode",
                    description = "Distraction blocking requires Usage Access and Display Over Other Apps. Your timer and focus sessions will still be tracked.",
                )
                Spacer(modifier = Modifier.height(16.dp))
            }
            AstryxButton(
                label = if (isFullBlockerReady) {
                    "Start Distraction Blocker"
                } else {
                    "Start Focus Session (Self-Discipline)"
                },
                icon = Icons.Rounded.PlayArrow,
                fillMaxWidth = true,
                size = AstryxButtonSize.LG,
                onClick = if (canStart) {
                    { onStart(title, effectiveDuration) }
                } else {
                    null
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SelectAppToBlockBottomSheet(
    state: StudyLockUiState,
    onDismiss: () -> Unit,
    onAddApp: (String, String) -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val blockedPkgs = state.blockedApps.map { it.packageName }.toSet()
    val available = state.installedApps.filter { app ->
        val matchesQuery = query.isBlank() ||
            app.appName.contains(query, ignoreCase = true) ||
            app.packageName.contains(query, ignoreCase = true)
        matchesQuery && !blockedPkgs.contains(app.packageName)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ax.bgCard,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(
                text = "Select App to Block",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = ax.textPrimary,
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Search installed apps...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(AstryxRadius.element),
            )
            Spacer(modifier = Modifier.height(16.dp))

            when {
                state.isLoadingApps -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }

                available.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (state.installedApps.isEmpty()) {
                                "No launchable apps found"
                            } else {
                                "No additional apps match query"
                            },
                            color = ax.textSecondary,
                        )
                    }
                }

                else -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(available, key = { it.packageName }) { app ->
                            AstryxItem(
                                icon = Icons.Rounded.Android,
                                title = app.appName,
                                subtitle = app.packageName,
                                trailing = {
                                    IconButton(
                                        onClick = { onAddApp(app.packageName, app.appName) },
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddCircleOutline,
                                            contentDescription = "Add ${app.appName}",
                                            tint = ax.accent,
                                        )
                                    }
                                },
                            )
                            AstryxDivider()
                        }
                    }
                }
            }
        }
    }
}
