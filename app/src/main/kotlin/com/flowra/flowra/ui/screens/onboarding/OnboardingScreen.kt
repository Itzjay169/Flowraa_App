package com.flowra.flowra.ui.screens.onboarding

import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs
import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CurrencyExchange
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.ui.components.AstryxBadge
import com.flowra.flowra.ui.components.PrimaryButton
import com.flowra.flowra.ui.theme.AppBrandColors
import com.flowra.flowra.ui.theme.AstryxMotion
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import kotlinx.coroutines.launch

private data class OnboardingPageData(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val color: Color,
)

private val onboardingPages = listOf(
    OnboardingPageData(
        icon = Icons.Rounded.CalendarMonth,
        title = "Plan your day",
        subtitle = "Create a daily and weekly timetable.\nStay organized and never miss an important task.",
        color = AppBrandColors.primaryIndigo,
    ),
    OnboardingPageData(
        icon = Icons.Rounded.NotificationsActive,
        title = "Get reminders even in silent mode",
        subtitle = "Strong notifications that work on silent.\nNever forget an important task or meeting.",
        color = AppBrandColors.studyBlue,
    ),
    OnboardingPageData(
        icon = Icons.Rounded.AccountBalanceWallet,
        title = "Track where your money goes",
        subtitle = "Log daily expenses and understand spending.\nSet budgets and save smarter.",
        color = AppBrandColors.successGreen,
    ),
)

@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    fun finishFlowAfterPermissions() {
        requestExactAlarmIfNeeded(context)
        viewModel.completeOnboarding()
        onFinished()
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ ->
        finishFlowAfterPermissions()
    }

    OnboardingScreen(
        state = state,
        onShowSetupSheet = viewModel::setShowSetupSheet,
        onUserNameChange = viewModel::updateUserName,
        onRoleSelected = viewModel::updateRole,
        onCurrencySelected = viewModel::updateCurrency,
        onBudgetChange = viewModel::updateBudgetInput,
        onCompleteSetup = {
            viewModel.setShowSetupSheet(false)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                finishFlowAfterPermissions()
            }
        },
    )
}

private fun requestExactAlarmIfNeeded(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        if (alarmManager != null && !alarmManager.canScheduleExactAlarms()) {
            runCatching {
                val intent = Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:${context.packageName}"),
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onShowSetupSheet: (Boolean) -> Unit,
    onUserNameChange: (String) -> Unit,
    onRoleSelected: (String) -> Unit,
    onCurrencySelected: (String) -> Unit,
    onBudgetChange: (String) -> Unit,
    onCompleteSetup: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        containerColor = ax.bgBody,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .safeDrawingPadding(),
        ) {
            // Top bar: 100% Offline badge + Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, top = 12.dp, end = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AstryxBadge(
                    label = "100% Offline",
                    tone = AstryxTone.SUCCESS,
                    showStatusDot = true,
                    isCompact = true,
                )
                TextButton(onClick = { onShowSetupSheet(true) }) {
                    Text(
                        text = "Skip",
                        color = ax.textSecondary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // 3 Intro pages
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
            ) { index ->
                val page = onboardingPages[index]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            // The artwork tilts and shrinks with the swipe, so it follows the finger
                            .graphicsLayer {
                                val offset = (pagerState.currentPage - index + pagerState.currentPageOffsetFraction)
                                    .coerceIn(-1f, 1f)
                                rotationZ = -14f * offset
                                scaleX = 1f - 0.25f * abs(offset)
                                scaleY = 1f - 0.25f * abs(offset)
                            }
                            .size(112.dp)
                            .background(
                                color = page.color.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(AstryxRadius.page),
                            )
                            .border(
                                BorderStroke(1.5.dp, page.color.copy(alpha = 0.25f)),
                                RoundedCornerShape(AstryxRadius.page),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = page.icon,
                            contentDescription = null,
                            tint = page.color,
                            modifier = Modifier.size(52.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(36.dp))
                    Text(
                        text = page.title,
                        color = ax.textPrimary,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.4).sp,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = page.subtitle,
                        color = ax.textSecondary,
                        fontSize = 15.sp,
                        lineHeight = 22.5.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // Bottom indicator dots + Next/Done FAB
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    repeat(onboardingPages.size) { index ->
                        val isCurrent = pagerState.currentPage == index
                        val width by animateDpAsState(
                            targetValue = if (isCurrent) 24.dp else 8.dp,
                            animationSpec = tween(
                                durationMillis = AstryxMotion.MEDIUM_MS,
                                easing = AstryxMotion.standardEasing,
                            ),
                            label = "onboardingDotWidth",
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .width(width)
                                .height(8.dp)
                                .background(
                                    color = if (isCurrent) ax.accent else ax.track,
                                    shape = RoundedCornerShape(4.dp),
                                ),
                        )
                    }
                }

                val isLastPage = pagerState.currentPage == onboardingPages.lastIndex
                FloatingActionButton(
                    onClick = {
                        if (!isLastPage) {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        } else {
                            onShowSetupSheet(true)
                        }
                    },
                    containerColor = ax.accent,
                    contentColor = ax.onAccent,
                    modifier = Modifier.semantics {
                        contentDescription = if (isLastPage) "Finish intro" else "Next page"
                    },
                ) {
                    Icon(
                        imageVector = if (isLastPage) {
                            Icons.Rounded.Check
                        } else {
                            Icons.AutoMirrored.Rounded.ArrowForward
                        },
                        contentDescription = if (isLastPage) "Open Setup" else "Next",
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }

    if (state.showSetupSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { onShowSetupSheet(false) },
            sheetState = sheetState,
            containerColor = ax.bgPopover,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            QuickSetupSheetContent(
                state = state,
                onUserNameChange = onUserNameChange,
                onRoleSelected = onRoleSelected,
                onCurrencySelected = onCurrencySelected,
                onBudgetChange = onBudgetChange,
                onCompleteSetup = onCompleteSetup,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun QuickSetupSheetContent(
    state: OnboardingUiState,
    onUserNameChange: (String) -> Unit,
    onRoleSelected: (String) -> Unit,
    onCurrencySelected: (String) -> Unit,
    onBudgetChange: (String) -> Unit,
    onCompleteSetup: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    var currencyExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp)
            .padding(top = 8.dp, bottom = 28.dp),
    ) {
        Text(
            text = "Quick Setup",
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = ax.textPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Set your preferences. You can change these later in Settings.",
            fontSize = 14.sp,
            color = ax.textSecondary,
        )
        Spacer(modifier = Modifier.height(24.dp))

        // Your Name (optional)
        Text(
            text = "Your Name (optional)",
            fontWeight = FontWeight.SemiBold,
            color = ax.textPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = state.userName,
            onValueChange = onUserNameChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("e.g. Alex") },
            leadingIcon = {
                Icon(imageVector = Icons.Rounded.Person, contentDescription = null)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            shape = RoundedCornerShape(AstryxRadius.element),
        )
        Spacer(modifier = Modifier.height(20.dp))

        // Role selector
        Text(
            text = "I am a...",
            fontWeight = FontWeight.SemiBold,
            color = ax.textPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AppConstants.userRoles.forEach { role ->
                val isSelected = state.selectedRole == role
                FilterChip(
                    selected = isSelected,
                    onClick = { onRoleSelected(role) },
                    label = {
                        Text(
                            text = role,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AppBrandColors.primaryIndigo.copy(alpha = 0.2f),
                        selectedLabelColor = AppBrandColors.primaryIndigo,
                    ),
                )
            }
        }
        Spacer(modifier = Modifier.height(20.dp))

        // Currency dropdown
        Text(
            text = "Currency",
            fontWeight = FontWeight.SemiBold,
            color = ax.textPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        ExposedDropdownMenuBox(
            expanded = currencyExpanded,
            onExpandedChange = { currencyExpanded = !currencyExpanded },
        ) {
            OutlinedTextField(
                value = "${state.selectedCurrencySymbol} ${state.selectedCurrencyCode}",
                onValueChange = {},
                readOnly = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                leadingIcon = {
                    Icon(imageVector = Icons.Rounded.CurrencyExchange, contentDescription = null)
                },
                trailingIcon = {
                    ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyExpanded)
                },
                shape = RoundedCornerShape(AstryxRadius.element),
            )
            ExposedDropdownMenu(
                expanded = currencyExpanded,
                onDismissRequest = { currencyExpanded = false },
            ) {
                AppConstants.currencies.forEach { (code, symbol) ->
                    DropdownMenuItem(
                        text = { Text("$symbol $code") },
                        onClick = {
                            onCurrencySelected(code)
                            currencyExpanded = false
                        },
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))

        // Monthly Budget (optional)
        Text(
            text = "Monthly Budget (optional)",
            fontWeight = FontWeight.SemiBold,
            color = ax.textPrimary,
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = state.monthlyBudgetInput,
            onValueChange = onBudgetChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("e.g. 5000") },
            leadingIcon = {
                Icon(imageVector = Icons.Rounded.AccountBalanceWallet, contentDescription = null)
            },
            prefix = { Text("${state.selectedCurrencySymbol} ") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(AstryxRadius.element),
        )
        Spacer(modifier = Modifier.height(32.dp))

        PrimaryButton(
            label = "Get Started",
            icon = Icons.Rounded.RocketLaunch,
            fillMaxWidth = true,
            onPressed = onCompleteSetup,
        )
    }
}
