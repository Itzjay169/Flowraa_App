package com.flowra.flowra.ui.screens.reports

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timelapse
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.flowra.flowra.core.util.CurrencyHelper
import com.flowra.flowra.ui.components.AstryxBanner
import com.flowra.flowra.ui.components.AstryxCard
import com.flowra.flowra.ui.components.AstryxDivider
import com.flowra.flowra.ui.components.AstryxSegment
import com.flowra.flowra.ui.components.AstryxSegmentedControl
import com.flowra.flowra.ui.components.ChartCard
import com.flowra.flowra.ui.components.StatCard
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxSpacing
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.component.rememberLineComponent
import com.patrykandpatrick.vico.compose.common.component.rememberTextComponent
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.compose.common.shape.rounded
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.CartesianValueFormatter
import com.patrykandpatrick.vico.core.cartesian.data.ColumnCartesianLayerModel
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import com.patrykandpatrick.vico.core.cartesian.layer.ColumnCartesianLayer
import com.patrykandpatrick.vico.core.common.component.LineComponent
import com.patrykandpatrick.vico.core.common.data.ExtraStore
import com.patrykandpatrick.vico.core.common.shape.CorneredShape
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ReportsRoute(
    viewModel: ReportsViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    ReportsScreen(
        state = state,
        onRefresh = viewModel::refresh,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: ReportsUiState,
    onRefresh: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = ax.bgBody,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = "Reports",
                            fontWeight = FontWeight.Bold,
                            color = ax.textPrimary,
                        )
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
                        AstryxSegment(
                            value = 0,
                            label = "Schedule",
                            icon = Icons.Rounded.CalendarMonth,
                        ),
                        AstryxSegment(
                            value = 1,
                            label = "Money",
                            icon = Icons.Rounded.Payments,
                        ),
                    ),
                    modifier = Modifier.padding(
                        start = AstryxSpacing.base,
                        end = AstryxSpacing.base,
                        bottom = AstryxSpacing.sm,
                    ),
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
                0 -> StudyReportTab(state = state, onRefresh = onRefresh)
                else -> MoneyReportTab(state = state, onRefresh = onRefresh)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StudyReportTab(
    state: ReportsUiState,
    onRefresh: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val successColor = ax.tone(AstryxTone.SUCCESS).solid
    val warnColor = ax.tone(AstryxTone.WARNING).solid
    val errColor = ax.tone(AstryxTone.ERROR).solid
    val orangeColor = ax.tone(AstryxTone.ORANGE).solid
    val infoColor = ax.tone(AstryxTone.INFO).solid

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("reports_schedule_list"),
            contentPadding = PaddingValues(top = AstryxSpacing.sm, bottom = 32.dp),
        ) {
            item(key = "schedule_stats_grid") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                        StatCard(
                            title = "Planned",
                            value = "${state.plannedMonth}",
                            icon = Icons.Rounded.EventNote,
                            color = ax.accent,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        StatCard(
                            title = "Completed",
                            value = "${state.completedMonth}",
                            icon = Icons.Rounded.TaskAlt,
                            color = successColor,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                        StatCard(
                            title = "Missed",
                            value = "${state.missedMonth}",
                            icon = Icons.Rounded.Cancel,
                            color = errColor,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        StatCard(
                            title = "Completion Rate",
                            value = "${state.monthCompletionRatePercent}%",
                            icon = Icons.AutoMirrored.Rounded.TrendingUp,
                            color = if (state.monthCompletionRatePercent >= 70) successColor else warnColor,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                        StatCard(
                            title = "Current Streak",
                            value = "${state.taskSnapshot.streakStats.currentStreak} Days",
                            subtitle = "Best: ${state.taskSnapshot.streakStats.bestStreak} days",
                            icon = Icons.Rounded.LocalFireDepartment,
                            color = orangeColor,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        StatCard(
                            title = "Study Hours",
                            value = "${String.format(Locale.US, "%.1f", state.taskSnapshot.streakStats.totalStudyHours)} hrs",
                            icon = Icons.Rounded.Timelapse,
                            color = infoColor,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }

            item(key = "weekly_study_chart") {
                ChartCard(
                    title = "This Week",
                    height = 200.dp,
                ) {
                    WeeklyStudyBarChart(
                        counts = state.weeklyCompletedCounts,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            item(key = "today_summary_card") {
                AstryxCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = AstryxSpacing.base, vertical = AstryxSpacing.sm),
                    contentPadding = PaddingValues(AstryxSpacing.lg),
                    elevation = AstryxElevation.LOW,
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Today's Summary",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = ax.textPrimary,
                        )
                        Spacer(modifier = Modifier.height(AstryxSpacing.md))
                        ReportStatRow(
                            label = "Tasks planned",
                            value = "${state.taskSnapshot.todayTotal}",
                            color = ax.accent,
                        )
                        ReportStatRow(
                            label = "Completed",
                            value = "${state.taskSnapshot.todayCompleted}",
                            color = successColor,
                        )
                        ReportStatRow(
                            label = "Missed",
                            value = "${state.taskSnapshot.todayMissed}",
                            color = errColor,
                        )
                        AstryxDivider(modifier = Modifier.padding(vertical = 10.dp))
                        val todayRatePct = (state.taskSnapshot.todayCompletionRate * 100.0).roundToInt()
                        ReportStatRow(
                            label = "Completion rate",
                            value = "$todayRatePct%",
                            color = if (state.taskSnapshot.todayCompletionRate >= 0.7) successColor else warnColor,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MoneyReportTab(
    state: ReportsUiState,
    onRefresh: () -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val symbol = state.currencySymbol
    val exp = state.expenseSnapshot
    val successColor = ax.tone(AstryxTone.SUCCESS).solid
    val errColor = ax.tone(AstryxTone.ERROR).solid
    val orangeColor = ax.tone(AstryxTone.ORANGE).solid

    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("reports_money_list"),
            contentPadding = PaddingValues(top = AstryxSpacing.sm, bottom = 32.dp),
        ) {
            item(key = "money_stats_grid") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                        StatCard(
                            title = "Monthly Total",
                            value = CurrencyHelper.formatCompact(exp.monthTotal, symbol),
                            icon = Icons.Rounded.AccountBalanceWallet,
                            color = errColor,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        StatCard(
                            title = "Daily Average",
                            value = CurrencyHelper.format(state.dailyAverage, symbol),
                            icon = Icons.Rounded.ShowChart,
                            color = orangeColor,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max)) {
                        StatCard(
                            title = "Top Category",
                            value = exp.topCategory,
                            icon = Icons.Rounded.Category,
                            color = ax.accent,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        if (state.hasBudget) {
                            StatCard(
                                title = "Budget Left",
                                value = CurrencyHelper.format(
                                    state.budgetRemaining.coerceAtLeast(0.0),
                                    symbol,
                                ),
                                subtitle = if (state.budgetRemaining < 0.0) "Over budget!" else null,
                                icon = Icons.Rounded.Savings,
                                color = if (state.budgetRemaining >= 0.0) successColor else errColor,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            if (exp.categoryTotals.isNotEmpty()) {
                item(key = "category_breakdown_chart") {
                    ChartCard(
                        title = "Category Breakdown",
                        height = 220.dp,
                    ) {
                        CategoryBreakdownBarChart(
                            categories = exp.categoryTotals,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            if (state.prevMonthTotal > 0.0) {
                item(key = "mom_comparison_banner") {
                    val isUp = state.monthOverMonthDiff > 0.0
                    AstryxBanner(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AstryxSpacing.base, vertical = 6.dp),
                        tone = if (isUp) AstryxTone.ERROR else AstryxTone.SUCCESS,
                        icon = if (isUp) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown,
                        title = if (isUp) {
                            "Spending is up ${state.monthOverMonthPercent}% vs last month"
                        } else {
                            "Spending is down ${state.monthOverMonthPercent}% vs last month"
                        },
                    )
                }
            }

            if (state.spendingInsight.isNotEmpty()) {
                item(key = "spending_insight_banner") {
                    AstryxBanner(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = AstryxSpacing.base, vertical = 6.dp),
                        tone = AstryxTone.INFO,
                        icon = Icons.Rounded.Lightbulb,
                        title = "Spending Insight",
                        description = state.spendingInsight,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportStatRow(
    label: String,
    value: String,
    color: Color,
) {
    val ax = LocalAstryxTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = ax.textSecondary,
        )
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = color,
        )
    }
}

@Composable
fun WeeklyStudyBarChart(
    counts: List<Int>,
    modifier: Modifier = Modifier,
) {
    val ax = LocalAstryxTheme.current
    val todayIdx = LocalDate.now().dayOfWeek.value - 1
    val safeCounts = remember(counts) {
        if (counts.size == 7) counts else List(7) { idx -> counts.getOrElse(idx) { 0 } }
    }
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(safeCounts) {
        modelProducer.runTransaction {
            columnSeries { series(safeCounts.map { it.toDouble() }) }
        }
    }

    val activeCol = rememberLineComponent(
        fill = fill(ax.accent),
        thickness = 24.dp,
        shape = CorneredShape.rounded(topLeftDp = 6f, topRightDp = 6f),
    )
    val mutedCol = rememberLineComponent(
        fill = fill(ax.accent.copy(alpha = 0.35f)),
        thickness = 24.dp,
        shape = CorneredShape.rounded(topLeftDp = 6f, topRightDp = 6f),
    )

    val columnProvider = remember(activeCol, mutedCol, todayIdx) {
        object : ColumnCartesianLayer.ColumnProvider {
            override fun getColumn(
                entry: ColumnCartesianLayerModel.Entry,
                seriesIndex: Int,
                extraStore: ExtraStore,
            ): LineComponent = if (entry.x.toInt() == todayIdx) activeCol else mutedCol

            override fun getWidestSeriesColumn(seriesIndex: Int, extraStore: ExtraStore): LineComponent = activeCol
        }
    }

    val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
    val bottomAxis = HorizontalAxis.rememberBottom(
        line = null,
        tick = null,
        guideline = null,
        label = rememberTextComponent(color = ax.textSecondary, textSize = 12.sp),
        valueFormatter = CartesianValueFormatter { _, x, _ ->
            dayLabels.getOrElse(x.toInt()) { " " }
        },
        itemPlacer = remember { HorizontalAxis.ItemPlacer.aligned(spacing = { 1 }) },
    )

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(columnProvider = columnProvider),
            bottomAxis = bottomAxis,
        ),
        modelProducer = modelProducer,
        modifier = modifier,
        animationSpec = null,
    )
}

@Composable
fun CategoryBreakdownBarChart(
    categories: Map<String, Double>,
    modifier: Modifier = Modifier,
) {
    val ax = LocalAstryxTheme.current
    val palette = listOf(
        ax.tone(AstryxTone.ORANGE).solid,
        ax.tone(AstryxTone.BLUE).solid,
        ax.accent,
        ax.tone(AstryxTone.TEAL).solid,
        ax.tone(AstryxTone.PINK).solid,
        ax.tone(AstryxTone.PURPLE).solid,
        ax.tone(AstryxTone.ERROR).solid,
        ax.textSecondary,
    )
    val entries = categories.entries.toList()
    val modelProducer = remember { CartesianChartModelProducer() }
    LaunchedEffect(entries) {
        if (entries.isNotEmpty()) {
            modelProducer.runTransaction {
                columnSeries { series(entries.map { it.value }) }
            }
        }
    }

    val colComponents = palette.map { colColor ->
        rememberLineComponent(
            fill = fill(colColor),
            thickness = 20.dp,
            shape = CorneredShape.rounded(topLeftDp = 6f, topRightDp = 6f),
        )
    }

    val columnProvider = remember(colComponents) {
        object : ColumnCartesianLayer.ColumnProvider {
            override fun getColumn(
                entry: ColumnCartesianLayerModel.Entry,
                seriesIndex: Int,
                extraStore: ExtraStore,
            ): LineComponent = colComponents[entry.x.toInt().coerceAtLeast(0) % colComponents.size]

            override fun getWidestSeriesColumn(seriesIndex: Int, extraStore: ExtraStore): LineComponent =
                colComponents.first()
        }
    }

    val labels = entries.map { (key, _) ->
        if (key.length > 6) "${key.take(6)}.." else key
    }
    val bottomAxis = HorizontalAxis.rememberBottom(
        line = null,
        tick = null,
        guideline = null,
        label = rememberTextComponent(color = ax.textSecondary, textSize = 10.sp),
        valueFormatter = CartesianValueFormatter { _, x, _ ->
            labels.getOrElse(x.toInt()) { " " }
        },
        itemPlacer = remember { HorizontalAxis.ItemPlacer.aligned(spacing = { 1 }) },
    )

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberColumnCartesianLayer(columnProvider = columnProvider),
            bottomAxis = bottomAxis,
        ),
        modelProducer = modelProducer,
        modifier = modifier,
        animationSpec = null,
    )
}
