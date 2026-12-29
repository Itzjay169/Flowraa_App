package com.flowra.flowra.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import com.flowra.flowra.ui.theme.AstryxMotion
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.flowra.flowra.BuildConfig
import com.flowra.flowra.core.update.AppUpdateManager
import com.flowra.flowra.data.preferences.SettingsManager
import com.flowra.flowra.ui.components.AppFooter
import com.flowra.flowra.ui.components.AppUpdateDialog
import com.flowra.flowra.ui.screens.donation.DonationRoute
import com.flowra.flowra.ui.screens.expenses.AddEditExpenseRoute
import com.flowra.flowra.ui.screens.expenses.ExpensesRoute
import com.flowra.flowra.ui.screens.focus.StudyFocusRoute
import com.flowra.flowra.ui.screens.home.HomeRoute
import com.flowra.flowra.ui.screens.onboarding.OnboardingRoute
import com.flowra.flowra.ui.webview.FlowraaWebShell
import com.flowra.flowra.ui.screens.reports.ReportsRoute
import com.flowra.flowra.ui.screens.settings.SettingsRoute
import com.flowra.flowra.ui.screens.studylock.StudyLockRoute
import com.flowra.flowra.ui.screens.task.AddEditTaskRoute
import com.flowra.flowra.ui.screens.timetable.TimetableRoute
import com.flowra.flowra.ui.theme.AstryxThemePreset
import com.flowra.flowra.ui.theme.FlowraaTheme
import com.flowra.flowra.ui.theme.LocalAstryxTheme

object FlowraaRoutes {
    const val ONBOARDING = "onboarding"
    const val MAIN = "main"
    const val ADD_TASK = "add-task"
    const val ADD_EXPENSE = "add-expense"
    const val FOCUS = "focus"
    const val STUDY_LOCK = "study-lock"
    const val DONATION = "donation"

    fun addTaskRoute(taskId: Int? = null, initialDate: String? = null): String {
        val params = buildList {
            if (taskId != null) add("taskId=$taskId")
            if (!initialDate.isNullOrEmpty()) add("date=$initialDate")
        }
        return if (params.isEmpty()) ADD_TASK else "$ADD_TASK?${params.joinToString("&")}"
    }

    fun addExpenseRoute(expenseId: Int? = null): String =
        if (expenseId != null) "$ADD_EXPENSE?expenseId=$expenseId" else ADD_EXPENSE

    fun focusRoute(taskId: Int? = null): String =
        if (taskId != null) "$FOCUS?taskId=$taskId" else FOCUS
}

@Composable
fun FlowraaAppRoot(
    settingsManager: SettingsManager,
    appUpdateManager: AppUpdateManager? = null,
    pendingDeepLinkRoute: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val settings by settingsManager.settingsFlow.collectAsState()
    val preset = AstryxThemePreset.fromKey(settings.astryxPresetKey)

    FlowraaTheme(
        preset = preset,
        themeMode = settings.themeMode,
    ) {
        var useComposeFallback by remember { mutableStateOf(false) }

        if (!useComposeFallback) {
            FlowraaWebShell(
                pendingDeepLinkRoute = pendingDeepLinkRoute,
                onDeepLinkConsumed = onDeepLinkConsumed,
                onUnsupportedFallback = { useComposeFallback = true },
            )
            return@FlowraaTheme
        }

        val navController = rememberNavController()
        val startDestination = if (settings.isOnboardingComplete) {
            FlowraaRoutes.MAIN
        } else {
            FlowraaRoutes.ONBOARDING
        }

        if (appUpdateManager != null) {
            val updateState by appUpdateManager.state.collectAsState()
            AppUpdateDialog(
                state = updateState,
                currentVersion = BuildConfig.VERSION_NAME,
                onUpdateNow = appUpdateManager::downloadAndInstall,
                onInstallApk = appUpdateManager::installDownloaded,
                onOpenBrowser = appUpdateManager::openDownloadInBrowser,
                onCancelDownload = appUpdateManager::cancelDownload,
                onDismiss = appUpdateManager::dismiss,
            )
        }

        LaunchedEffect(pendingDeepLinkRoute, settings.isOnboardingComplete) {
            if (!pendingDeepLinkRoute.isNullOrEmpty() && settings.isOnboardingComplete) {
                navController.navigate(pendingDeepLinkRoute) {
                    launchSingleTop = true
                }
                onDeepLinkConsumed()
            }
        }

        NavHost(
            navController = navController,
            startDestination = startDestination,
            // Stops the window colour flashing through while two screens cross-fade
            modifier = Modifier.background(LocalAstryxTheme.current.bgBody),
            enterTransition = {
                slideInHorizontally(tween(AstryxMotion.MEDIUM_MS, easing = AstryxMotion.standardEasing)) { it / 5 } +
                    fadeIn(tween(AstryxMotion.FAST_MS))
            },
            exitTransition = { fadeOut(tween(AstryxMotion.FAST_MS, easing = AstryxMotion.exitEasing)) },
            popEnterTransition = { fadeIn(tween(AstryxMotion.FAST_MS)) },
            popExitTransition = {
                slideOutHorizontally(tween(AstryxMotion.FAST_MS * 2, easing = AstryxMotion.exitEasing)) { it / 5 } +
                    fadeOut(tween(AstryxMotion.FAST_MS * 2))
            },
        ) {
            composable(FlowraaRoutes.ONBOARDING) {
                OnboardingRoute(
                    onFinished = {
                        navController.navigate(FlowraaRoutes.MAIN) {
                            popUpTo(FlowraaRoutes.ONBOARDING) { inclusive = true }
                        }
                    },
                )
            }
            composable(FlowraaRoutes.MAIN) {
                MainShellScreen(
                    onNavigateAddTask = { taskId, date ->
                        navController.navigate(FlowraaRoutes.addTaskRoute(taskId, date))
                    },
                    onNavigateAddExpense = { expenseId ->
                        navController.navigate(FlowraaRoutes.addExpenseRoute(expenseId))
                    },
                    onNavigateFocus = { taskId ->
                        navController.navigate(FlowraaRoutes.focusRoute(taskId))
                    },
                    onNavigateStudyLock = {
                        navController.navigate(FlowraaRoutes.STUDY_LOCK)
                    },
                    onNavigateDonation = {
                        navController.navigate(FlowraaRoutes.DONATION)
                    },
                )
            }
            composable(
                route = "${FlowraaRoutes.ADD_TASK}?taskId={taskId}&date={date}",
                arguments = listOf(
                    navArgument("taskId") {
                        type = NavType.IntType
                        defaultValue = -1
                    },
                    navArgument("date") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    },
                ),
            ) { backStackEntry ->
                val taskIdArg = backStackEntry.arguments?.getInt("taskId") ?: -1
                val dateArg = backStackEntry.arguments?.getString("date")
                AddEditTaskRoute(
                    taskId = if (taskIdArg > 0) taskIdArg else null,
                    initialDate = dateArg,
                    onNavigateBack = { _ -> navController.popBackStack() },
                )
            }
            composable(
                route = "${FlowraaRoutes.ADD_EXPENSE}?expenseId={expenseId}",
                arguments = listOf(
                    navArgument("expenseId") {
                        type = NavType.IntType
                        defaultValue = -1
                    },
                ),
            ) { backStackEntry ->
                val expenseIdArg = backStackEntry.arguments?.getInt("expenseId") ?: -1
                AddEditExpenseRoute(
                    expenseId = if (expenseIdArg > 0) expenseIdArg else null,
                    onNavigateBack = { _ -> navController.popBackStack() },
                )
            }
            composable(
                route = "${FlowraaRoutes.FOCUS}?taskId={taskId}",
                arguments = listOf(
                    navArgument("taskId") {
                        type = NavType.IntType
                        defaultValue = -1
                    },
                ),
            ) { backStackEntry ->
                val taskIdArg = backStackEntry.arguments?.getInt("taskId") ?: -1
                StudyFocusRoute(
                    taskId = if (taskIdArg > 0) taskIdArg else null,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(FlowraaRoutes.STUDY_LOCK) {
                StudyLockRoute(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(FlowraaRoutes.DONATION) {
                DonationRoute(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

@Composable
fun MainShellScreen(
    onNavigateAddTask: (Int?, String?) -> Unit,
    onNavigateAddExpense: (Int?) -> Unit,
    onNavigateFocus: (Int?) -> Unit,
    onNavigateStudyLock: () -> Unit,
    onNavigateDonation: () -> Unit,
) {
    var currentTab by rememberSaveable { mutableIntStateOf(0) }
    // Keeps each tab's scroll position, so entrances play once instead of on every switch
    val tabStates = rememberSaveableStateHolder()
    val ax = LocalAstryxTheme.current

    Scaffold(
        containerColor = ax.bgBody,
        bottomBar = {
            AppFooter(
                currentIndex = currentTab,
                onTabSelected = { currentTab = it },
            )
        },
    ) { innerPadding ->
        AnimatedContent(
            targetState = currentTab,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                val slide = tween<IntOffset>(AstryxMotion.MEDIUM_MS, easing = AstryxMotion.standardEasing)
                (slideInHorizontally(slide) { direction * it / 8 } + fadeIn(tween(AstryxMotion.FAST_MS)))
                    .togetherWith(fadeOut(tween(AstryxMotion.FAST_MS / 2)))
            },
            label = "tabContent",
        ) { tab ->
            tabStates.SaveableStateProvider(tab) {
                when (tab) {
                    0 -> HomeRoute(
                        onAddTask = { onNavigateAddTask(null, null) },
                        onEditTask = { id -> onNavigateAddTask(id, null) },
                        onAddExpense = { onNavigateAddExpense(null) },
                        onOpenFocus = onNavigateFocus,
                        onOpenStudyLock = onNavigateStudyLock,
                    )
                    1 -> TimetableRoute(
                        onAddTask = { dateStr -> onNavigateAddTask(null, dateStr) },
                        onEditTask = { id -> onNavigateAddTask(id, null) },
                        onFocusTask = onNavigateFocus,
                    )
                    2 -> ExpensesRoute(
                        onAddExpense = { onNavigateAddExpense(null) },
                        onEditExpense = { id -> onNavigateAddExpense(id) },
                    )
                    3 -> ReportsRoute()
                    4 -> SettingsRoute(
                        onOpenStudyLock = onNavigateStudyLock,
                        onOpenDonation = onNavigateDonation,
                    )
                }
            }
        }
    }
}
