package com.flowra.flowra.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LockClock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.flowra.flowra.R
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.core.util.CurrencyHelper
import com.flowra.flowra.domain.model.AppThemeMode
import com.flowra.flowra.ui.components.AstryxBadge
import com.flowra.flowra.ui.components.AstryxBanner
import com.flowra.flowra.ui.components.AstryxButton
import com.flowra.flowra.ui.components.AstryxButtonSize
import com.flowra.flowra.ui.components.AstryxButtonVariant
import com.flowra.flowra.ui.components.AstryxCard
import com.flowra.flowra.ui.components.AstryxCardVariant
import com.flowra.flowra.ui.components.AstryxDivider
import com.flowra.flowra.ui.components.AstryxItem
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxSpacing
import com.flowra.flowra.ui.theme.AstryxThemeData
import com.flowra.flowra.ui.theme.AstryxThemePreset
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme

@Composable
fun SettingsRoute(
    onOpenStudyLock: () -> Unit,
    onOpenDonation: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val event by viewModel.events.collectAsState()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.onPermissionGrantedAndReschedule()
        } else {
            viewModel.openNotificationSettings()
        }
    }

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        viewModel.onCsvDocumentUriSelected(context, uri)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, ev ->
            if (ev == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(event) {
        when (val ev = event) {
            is SettingsEvent.ShowMessage -> {
                viewModel.consumeEvent()
                snackbarHostState.showSnackbar(ev.message)
            }

            is SettingsEvent.LaunchCsvDocumentPicker -> {
                viewModel.consumeEvent()
                createCsvLauncher.launch(ev.suggestedFileName)
            }

            null -> Unit
        }
    }

    SettingsScreen(
        state = state,
        snackbarHostState = snackbarHostState,
        onNotificationPermissionClick = {
            if (!state.permissions.notification) {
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
            }
        },
        onExactAlarmPermissionClick = {
            if (!state.permissions.exactAlarm) {
                viewModel.openExactAlarmSettings()
            }
        },
        onPreAlertEnabledChange = viewModel::setPreAlertEnabled,
        onPreAlertMinutesChange = viewModel::setPreAlertMinutes,
        onOpenStudyLock = onOpenStudyLock,
        onUserNameSave = viewModel::setUserName,
        onUserRoleSave = viewModel::setUserRole,
        onThemeModeSave = viewModel::setThemeMode,
        onAstryxPresetSelect = viewModel::setAstryxPreset,
        onCurrencySave = viewModel::setCurrency,
        onMonthlyBudgetSave = viewModel::setMonthlyBudget,
        onExportExpensesClick = viewModel::prepareExpensesCsvExport,
        onClearAllDataConfirm = viewModel::clearAllData,
        onCheckForUpdates = viewModel::checkForUpdates,
        onOpenDonation = onOpenDonation,
        onOpenGithubProfile = {
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(AppConstants.GITHUB_PROFILE_URL)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onNotificationPermissionClick: () -> Unit,
    onExactAlarmPermissionClick: () -> Unit,
    onPreAlertEnabledChange: (Boolean) -> Unit,
    onPreAlertMinutesChange: (Int) -> Unit,
    onOpenStudyLock: () -> Unit,
    onUserNameSave: (String) -> Unit,
    onUserRoleSave: (String) -> Unit,
    onThemeModeSave: (AppThemeMode) -> Unit,
    onAstryxPresetSelect: (AstryxThemePreset) -> Unit,
    onCurrencySave: (String, String) -> Unit,
    onMonthlyBudgetSave: (Double) -> Unit,
    onExportExpensesClick: () -> Unit,
    onClearAllDataConfirm: () -> Unit,
    onCheckForUpdates: () -> Unit = {},
    onOpenDonation: () -> Unit,
    onOpenGithubProfile: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val uriHandler = LocalUriHandler.current
    val settings = state.settings
    val perms = state.permissions
    val successColor = ax.tone(AstryxTone.SUCCESS).solid
    val warningColor = ax.tone(AstryxTone.WARNING).solid
    val errorColor = ax.tone(AstryxTone.ERROR).solid

    var showNameDialog by remember { mutableStateOf(false) }
    var showRoleDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showCurrencyDialog by remember { mutableStateOf(false) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showClearDataDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = ax.bgBody,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        fontWeight = FontWeight.Bold,
                        color = ax.textPrimary,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ax.bgBody,
                    titleContentColor = ax.textPrimary,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("settings_list"),
            contentPadding = PaddingValues(
                start = AstryxSpacing.base,
                top = AstryxSpacing.sm,
                end = AstryxSpacing.base,
                bottom = 40.dp,
            ),
        ) {
            // ── Notifications ────────────────────────────────────────
            item(key = "section_notifications") {
                SettingsSectionTitle("Notifications")
                AstryxCard(
                    contentPadding = PaddingValues(0.dp),
                    elevation = AstryxElevation.LOW,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AstryxItem(
                            icon = Icons.Rounded.Notifications,
                            iconColor = if (perms.notification) successColor else warningColor,
                            title = "Notification Permission",
                            subtitle = if (perms.notification) "Enabled" else "Disabled — tap to enable",
                            trailing = {
                                AstryxBadge(
                                    label = if (perms.notification) "Enabled" else "Fix",
                                    tone = if (perms.notification) AstryxTone.SUCCESS else AstryxTone.WARNING,
                                    isCompact = true,
                                )
                            },
                            onClick = onNotificationPermissionClick,
                        )
                        AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                        AstryxItem(
                            icon = Icons.Rounded.Alarm,
                            iconColor = if (perms.exactAlarm) successColor else warningColor,
                            title = "Exact Alarm Permission",
                            subtitle = if (perms.exactAlarm) "Allowed" else "Not allowed — reminders may be delayed",
                            trailing = {
                                AstryxBadge(
                                    label = if (perms.exactAlarm) "Allowed" else "Fix",
                                    tone = if (perms.exactAlarm) AstryxTone.SUCCESS else AstryxTone.WARNING,
                                    isCompact = true,
                                )
                            },
                            onClick = onExactAlarmPermissionClick,
                        )
                        AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                        AstryxItem(
                            icon = Icons.Rounded.AlarmAdd,
                            title = "Pre-alert before tasks",
                            subtitle = "${settings.preAlertMinutes} minutes before start time",
                            onClick = { onPreAlertEnabledChange(!settings.preAlertEnabled) },
                            trailing = {
                                Switch(
                                    checked = settings.preAlertEnabled,
                                    onCheckedChange = onPreAlertEnabledChange,
                                )
                            },
                        )
                        if (settings.preAlertEnabled) {
                            AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                            PreAlertMinutesDropdown(
                                selectedMinutes = settings.preAlertMinutes,
                                onSelected = onPreAlertMinutesChange,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(AstryxSpacing.sm))
                AstryxBanner(
                    tone = AstryxTone.WARNING,
                    icon = Icons.Rounded.DoNotDisturbOn,
                    title = "Silent / Do Not Disturb Tip",
                    description = "To receive sound during silent mode, allow Flowraa under Do Not Disturb exceptions or allow Alarms & reminders in Settings → Apps → Flowraa → Notifications.",
                    isCollapsible = true,
                )
            }

            // ── Distraction Blocker ──────────────────────────────────
            item(key = "section_blocker") {
                SettingsSectionTitle("Distraction Blocker")
                AstryxCard(
                    contentPadding = PaddingValues(0.dp),
                    elevation = AstryxElevation.LOW,
                ) {
                    AstryxItem(
                        icon = Icons.Rounded.LockClock,
                        iconColor = ax.tone(AstryxTone.PURPLE).icon,
                        title = "Study Lock",
                        subtitle = "Configure blocked apps & full-screen focus shield",
                        onClick = onOpenStudyLock,
                    )
                }
            }

            // ── Profile ──────────────────────────────────────────────
            item(key = "section_profile") {
                SettingsSectionTitle("Profile")
                AstryxCard(
                    contentPadding = PaddingValues(0.dp),
                    elevation = AstryxElevation.LOW,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AstryxItem(
                            icon = Icons.Rounded.Person,
                            title = "Name",
                            subtitle = settings.userName.ifEmpty { "Not set — tap to add" },
                            onClick = { showNameDialog = true },
                        )
                        AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                        AstryxItem(
                            icon = Icons.Rounded.Badge,
                            title = "Role",
                            subtitle = settings.userRole,
                            onClick = { showRoleDialog = true },
                        )
                    }
                }
            }

            // ── Appearance ───────────────────────────────────────────
            item(key = "section_appearance") {
                val activePreset = AstryxThemePreset.fromKey(settings.astryxPresetKey)
                SettingsSectionTitle("Appearance")
                AstryxCard(
                    contentPadding = PaddingValues(0.dp),
                    elevation = AstryxElevation.LOW,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AstryxItem(
                            icon = if (ax.isDark) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            title = "Theme",
                            subtitle = when (settings.themeMode) {
                                AppThemeMode.LIGHT -> "Light mode"
                                AppThemeMode.DARK -> "Dark mode"
                                AppThemeMode.SYSTEM -> "System default"
                            },
                            onClick = { showThemeDialog = true },
                        )
                        AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Astryx Design Palette",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ax.textPrimary,
                                )
                                AstryxBadge(
                                    label = activePreset.displayName,
                                    tone = AstryxTone.ACCENT,
                                    isCompact = true,
                                )
                            }
                            Spacer(modifier = Modifier.height(AstryxSpacing.sm))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AstryxThemePreset.entries.forEach { preset ->
                                    val selected = activePreset == preset
                                    val preview = AstryxThemeData.forPreset(preset, ax.isDark)
                                    val shortLabel = preset.displayName
                                        .replaceFirst("Astryx ", "")
                                        .replaceFirst("Flowraa ", "")
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(AstryxRadius.element))
                                            .background(if (selected) preview.accentMuted else ax.bgMuted)
                                            .border(
                                                width = if (selected) 1.5.dp else 1.dp,
                                                color = if (selected) preview.accent else ax.border,
                                                shape = RoundedCornerShape(AstryxRadius.element),
                                            )
                                            .clickable { onAstryxPresetSelect(preset) }
                                            .padding(horizontal = 11.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .background(preview.accent, CircleShape)
                                                .border(1.5.dp, preview.bgCard, CircleShape),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = shortLabel,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = ax.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ── Budget & Currency ────────────────────────────────────
            item(key = "section_budget_currency") {
                SettingsSectionTitle("Budget & Currency")
                AstryxCard(
                    contentPadding = PaddingValues(0.dp),
                    elevation = AstryxElevation.LOW,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AstryxItem(
                            icon = Icons.Rounded.CurrencyExchange,
                            title = "Currency",
                            subtitle = "${settings.currencySymbol} (${settings.currencyCode})",
                            onClick = { showCurrencyDialog = true },
                        )
                        AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                        AstryxItem(
                            icon = Icons.Rounded.Savings,
                            iconColor = successColor,
                            title = "Monthly Budget",
                            subtitle = if (settings.monthlyBudget > 0.0) {
                                CurrencyHelper.format(settings.monthlyBudget, settings.currencySymbol)
                            } else {
                                "Not set"
                            },
                            onClick = { showBudgetDialog = true },
                        )
                    }
                }
            }

            // ── Data ─────────────────────────────────────────────────
            item(key = "section_data") {
                SettingsSectionTitle("Data")
                AstryxCard(
                    contentPadding = PaddingValues(0.dp),
                    elevation = AstryxElevation.LOW,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AstryxItem(
                            icon = Icons.Rounded.Download,
                            title = "Export Expenses as CSV",
                            subtitle = "Save to phone storage",
                            onClick = onExportExpensesClick,
                        )
                        AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                        AstryxItem(
                            icon = Icons.Rounded.DeleteForever,
                            iconColor = errorColor,
                            title = "Clear All Data",
                            subtitle = "Delete all tasks, expenses, and budgets",
                            titleColor = errorColor,
                            onClick = { showClearDataDialog = true },
                        )
                    }
                }
            }

            // ── About ────────────────────────────────────────────────
            item(key = "section_about") {
                SettingsSectionTitle("About")
                AstryxCard(
                    contentPadding = PaddingValues(0.dp),
                    elevation = AstryxElevation.LOW,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        AstryxItem(
                            icon = Icons.Rounded.SystemUpdate,
                            iconColor = if (state.availableUpdate != null) successColor else ax.accent,
                            title = "Check for Updates",
                            subtitle = if (state.availableUpdate != null) {
                                "Flowraa v${state.availableUpdate.version} ready to download"
                            } else {
                                "${state.versionLabel} · GitHub Releases"
                            },
                            trailing = if (state.availableUpdate != null) {
                                {
                                    AstryxBadge(
                                        label = "v${state.availableUpdate.version}",
                                        tone = AstryxTone.SUCCESS,
                                        isCompact = true,
                                    )
                                }
                            } else {
                                null
                            },
                            onClick = onCheckForUpdates,
                        )
                        AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                        AstryxItem(
                            icon = Icons.Rounded.Favorite,
                            iconColor = ax.tone(AstryxTone.PINK).solid,
                            title = "About the Developer",
                            subtitle = "Connect & support",
                            onClick = onOpenDonation,
                        )
                        AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                        AstryxItem(
                            icon = Icons.Rounded.PrivacyTip,
                            title = "Privacy Policy",
                            subtitle = "What stays on your phone",
                            onClick = { runCatching { uriHandler.openUri(AppConstants.PRIVACY_POLICY_URL) } },
                        )
                        AstryxDivider(modifier = Modifier.padding(start = 62.dp))
                        AstryxItem(
                            icon = Icons.Rounded.Info,
                            title = "About Flowraa",
                            subtitle = state.versionLabel,
                            onClick = { showAboutDialog = true },
                        )
                    }
                }
            }
        }
    }

    if (showNameDialog) {
        var nameInput by remember { mutableStateOf(settings.userName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            title = { Text("Your Name") },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    singleLine = true,
                    placeholder = { Text("Enter your name") },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                AstryxButton(
                    label = "Save",
                    size = AstryxButtonSize.SM,
                    onClick = {
                        onUserNameSave(nameInput.trim())
                        showNameDialog = false
                    },
                )
            },
        )
    }

    if (showRoleDialog) {
        AlertDialog(
            onDismissRequest = { showRoleDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            title = { Text("Select Your Role") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AppConstants.userRoles.forEach { role ->
                        SelectionListRow(
                            label = role,
                            selected = settings.userRole == role,
                            onClick = {
                                onUserRoleSave(role)
                                showRoleDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {},
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            title = { Text("Choose Theme") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        Triple(AppThemeMode.SYSTEM, "System Default", Icons.Rounded.BrightnessAuto),
                        Triple(AppThemeMode.LIGHT, "Light Mode", Icons.Rounded.LightMode),
                        Triple(AppThemeMode.DARK, "Dark Mode", Icons.Rounded.DarkMode),
                    ).forEach { (mode, label, icon) ->
                        SelectionListRow(
                            label = label,
                            icon = icon,
                            selected = settings.themeMode == mode,
                            onClick = {
                                onThemeModeSave(mode)
                                showThemeDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {},
        )
    }

    if (showCurrencyDialog) {
        AlertDialog(
            onDismissRequest = { showCurrencyDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            title = { Text("Select Currency") },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AppConstants.currencies.entries.forEach { (code, sym) ->
                        SelectionListRow(
                            label = "$sym $code",
                            selected = settings.currencyCode == code,
                            onClick = {
                                onCurrencySave(code, sym)
                                showCurrencyDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {},
        )
    }

    if (showBudgetDialog) {
        var budgetInput by remember {
            mutableStateOf(
                if (settings.monthlyBudget > 0.0) {
                    settings.monthlyBudget.toInt().toString()
                } else {
                    ""
                },
            )
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            title = { Text("Set Monthly Budget") },
            text = {
                OutlinedTextField(
                    value = budgetInput,
                    onValueChange = { budgetInput = it },
                    singleLine = true,
                    placeholder = { Text("Enter amount") },
                    prefix = { Text("${settings.currencySymbol} ") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onMonthlyBudgetSave(0.0)
                        showBudgetDialog = false
                    },
                ) { Text("Clear") }
            },
            confirmButton = {
                AstryxButton(
                    label = "Save",
                    size = AstryxButtonSize.SM,
                    onClick = {
                        val parsed = budgetInput.trim().toDoubleOrNull()
                        if (parsed != null && parsed > 0.0) {
                            onMonthlyBudgetSave(parsed)
                        }
                        showBudgetDialog = false
                    },
                )
            },
        )
    }

    if (showClearDataDialog) {
        AlertDialog(
            onDismissRequest = { showClearDataDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            title = { Text("Clear All Data") },
            text = {
                Text("This will permanently delete all tasks, expenses, budgets, and settings.\n\nThis action cannot be undone.")
            },
            dismissButton = {
                TextButton(onClick = { showClearDataDialog = false }) { Text("Cancel") }
            },
            confirmButton = {
                AstryxButton(
                    label = "Delete Everything",
                    variant = AstryxButtonVariant.DESTRUCTIVE,
                    size = AstryxButtonSize.SM,
                    onClick = {
                        showClearDataDialog = false
                        onClearAllDataConfirm()
                    },
                )
            },
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(AstryxRadius.element))
                            .background(ax.accentMuted)
                            .border(1.dp, ax.border, RoundedCornerShape(AstryxRadius.element)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.vexora_logo),
                            contentDescription = "Vexora Technology Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Flowraa",
                            fontWeight = FontWeight.ExtraBold,
                            color = ax.textPrimary,
                        )
                        Text(
                            text = "By Vexora Technology",
                            fontSize = 11.5.sp,
                            color = ax.accent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    AstryxBadge(
                        label = state.versionLabel,
                        tone = AstryxTone.ACCENT,
                        isCompact = true,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = AppConstants.APP_DESCRIPTION,
                        color = ax.textSecondary,
                        lineHeight = 19.sp,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AstryxCard(
                        variant = AstryxCardVariant.TINTED,
                        tone = AstryxTone.ACCENT,
                        contentPadding = PaddingValues(10.dp),
                    ) {
                        Column {
                            Text(
                                text = "Crafted by Vexora Technology for students",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = ax.accent,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Lead Developer: Jay",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = ax.textPrimary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "• 100% offline\n• No ads, no tracking\n• No account required\n• Your data stays on your phone",
                        fontSize = 13.sp,
                        color = ax.textSecondary,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = AppConstants.COPYRIGHT_CLAIM,
                        fontSize = 11.sp,
                        color = ax.textSecondary,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onOpenGithubProfile) { Text("GitHub") }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            },
        )
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    val ax = LocalAstryxTheme.current
    Text(
        text = title,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        color = ax.accent,
        letterSpacing = 0.4.sp,
        modifier = Modifier.padding(start = 4.dp, top = 20.dp, end = 4.dp, bottom = 8.dp),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PreAlertMinutesDropdown(
    selectedMinutes: Int,
    onSelected: (Int) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(AstryxSpacing.md),
    ) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth(),
        ) {
            OutlinedTextField(
                value = "$selectedMinutes minutes before",
                onValueChange = {},
                readOnly = true,
                label = { Text("Pre-alert time") },
                leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                shape = RoundedCornerShape(AstryxRadius.element),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
            ) {
                listOf(5, 10, 15).forEach { mins ->
                    DropdownMenuItem(
                        text = { Text("$mins minutes before") },
                        onClick = {
                            onSelected(mins)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionListRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    icon: ImageVector? = null,
) {
    val ax = LocalAstryxTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ax.iconPrimary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = label,
            fontSize = 14.5.sp,
            color = ax.textPrimary,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = ax.accent,
            )
        }
    }
}
