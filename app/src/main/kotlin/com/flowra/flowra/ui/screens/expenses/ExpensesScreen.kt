package com.flowra.flowra.ui.screens.expenses

import androidx.compose.foundation.lazy.itemsIndexed
import com.flowra.flowra.ui.motion.entrance
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewDay
import androidx.compose.material.icons.rounded.CalendarViewMonth
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.flowra.flowra.core.constants.AppConstants
import com.flowra.flowra.core.util.CurrencyHelper
import com.flowra.flowra.domain.model.DailyExpenseTrend
import com.flowra.flowra.domain.model.Expense
import com.flowra.flowra.domain.model.ExpenseGroup
import com.flowra.flowra.domain.model.ExpenseGroupBy
import com.flowra.flowra.ui.components.AstryxBadge
import com.flowra.flowra.ui.components.AstryxButton
import com.flowra.flowra.ui.components.AstryxButtonSize
import com.flowra.flowra.ui.components.AstryxButtonVariant
import com.flowra.flowra.ui.components.AstryxCard
import com.flowra.flowra.ui.components.AstryxSegment
import com.flowra.flowra.ui.components.AstryxSegmentedControl
import com.flowra.flowra.ui.components.BudgetProgressBar
import com.flowra.flowra.ui.components.ChartCard
import com.flowra.flowra.ui.components.EmptyState
import com.flowra.flowra.ui.components.ExpenseCard
import com.flowra.flowra.ui.components.SectionHeader
import com.flowra.flowra.ui.components.StatCard
import com.flowra.flowra.ui.theme.AstryxElevation
import com.flowra.flowra.ui.theme.AstryxMotion
import com.flowra.flowra.ui.theme.AstryxRadius
import com.flowra.flowra.ui.theme.AstryxSpacing
import com.flowra.flowra.ui.theme.AstryxTone
import com.flowra.flowra.ui.theme.LocalAstryxTheme
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.layer.continuous
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLine
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberLineCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.compose.common.fill
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.lineSeries
import com.patrykandpatrick.vico.core.cartesian.layer.LineCartesianLayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ExpensesRoute(
    onAddExpense: () -> Unit,
    onEditExpense: (Int) -> Unit,
    viewModel: ExpensesViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()

    ExpensesScreen(
        state = state,
        onRefresh = viewModel::refresh,
        onSelectGroupBy = viewModel::selectGroupBy,
        onSearchQueryChange = viewModel::updateSearchQuery,
        onSelectCategory = viewModel::selectCategory,
        onClearFilters = viewModel::clearFilters,
        onAddExpense = onAddExpense,
        onEditExpense = { expense -> expense.id?.let(onEditExpense) },
        onDeleteExpense = { expense -> expense.id?.let(viewModel::deleteExpense) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    state: ExpensesUiState,
    onRefresh: () -> Unit,
    onSelectGroupBy: (ExpenseGroupBy) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onClearFilters: () -> Unit,
    onAddExpense: () -> Unit,
    onEditExpense: (Expense) -> Unit,
    onDeleteExpense: (Expense) -> Unit,
) {
    val ax = LocalAstryxTheme.current
    val symbol = state.currencySymbol
    val snapshot = state.snapshot
    var pendingDelete by remember { mutableStateOf<Expense?>(null) }

    Scaffold(
        containerColor = ax.bgBody,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Expenses",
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddExpense,
                containerColor = ax.accent,
                contentColor = ax.onAccent,
                shape = RoundedCornerShape(AstryxRadius.container),
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add Expense")
            }
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("expenses_list"),
                contentPadding = PaddingValues(bottom = 100.dp),
            ) {
                // Summary cards
                item(key = "summary_stats") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    ) {
                        StatCard(
                            title = "Today",
                            value = CurrencyHelper.format(snapshot.todayTotal, symbol),
                            icon = Icons.Rounded.Today,
                            color = ax.tone(AstryxTone.ORANGE).solid,
                            modifier = Modifier.weight(1f),
                        )
                        StatCard(
                            title = "This Month",
                            value = CurrencyHelper.formatCompact(snapshot.monthTotal, symbol),
                            icon = Icons.Rounded.CalendarMonth,
                            color = ax.tone(AstryxTone.ERROR).solid,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Budget progress
                if (state.settings.monthlyBudget > 0.0) {
                    item(key = "budget_progress") {
                        BudgetProgressBar(
                            label = "Monthly Budget",
                            spent = snapshot.monthTotal,
                            limit = state.settings.monthlyBudget,
                            currencySymbol = symbol,
                        )
                    }
                }

                // Category donut chart
                if (snapshot.categoryTotals.isNotEmpty()) {
                    item(key = "category_pie") {
                        ChartCard(
                            title = "By Category",
                            height = 220.dp,
                        ) {
                            ExpenseCategoryDonutChart(
                                categories = snapshot.categoryTotals,
                                total = snapshot.monthTotal,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                // 30-day spending trend chart
                if (snapshot.dailyTrend.isNotEmpty()) {
                    item(key = "spending_trend") {
                        ChartCard(
                            title = "Last 30 Days Trend",
                            height = 180.dp,
                        ) {
                            ExpenseTrendLineChart(
                                trend = snapshot.dailyTrend,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                // Top stats row
                if (snapshot.categoryTotals.isNotEmpty()) {
                    item(key = "top_stats") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            InfoStatTile(
                                label = "Top Category",
                                value = snapshot.topCategory,
                                icon = Icons.Rounded.Category,
                                color = ax.accent,
                                modifier = Modifier.weight(1f),
                            )
                            InfoStatTile(
                                label = "Most Expensive Day",
                                value = snapshot.getMostExpensiveDay(),
                                icon = Icons.AutoMirrored.Rounded.TrendingUp,
                                color = ax.tone(AstryxTone.ERROR).solid,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Section header, grouping, search, category pills
                item(key = "filters_header") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SectionHeader(title = "Recent Expenses")
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = AstryxSpacing.base,
                                    vertical = AstryxSpacing.xs,
                                ),
                        ) {
                            AstryxSegmentedControl(
                                value = state.groupBy,
                                onChanged = onSelectGroupBy,
                                segments = listOf(
                                    AstryxSegment(
                                        value = ExpenseGroupBy.DAY,
                                        label = "Day",
                                        icon = Icons.Rounded.CalendarViewDay,
                                    ),
                                    AstryxSegment(
                                        value = ExpenseGroupBy.WEEK,
                                        label = "Week",
                                        icon = Icons.Rounded.CalendarViewWeek,
                                    ),
                                    AstryxSegment(
                                        value = ExpenseGroupBy.MONTH,
                                        label = "Month",
                                        icon = Icons.Rounded.CalendarViewMonth,
                                    ),
                                ),
                            )
                        }
                        Spacer(modifier = Modifier.height(AstryxSpacing.xs))

                        OutlinedTextField(
                            value = state.searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            placeholder = { Text("Search expenses...") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            trailingIcon = if (state.searchQuery.isNotEmpty()) {
                                {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Clear,
                                            contentDescription = "Clear search",
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            shape = RoundedCornerShape(AstryxRadius.element),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf("All", *AppConstants.expenseCategories.toTypedArray()).forEach { cat ->
                                val isSelected = state.selectedCategory == cat
                                val bgColor by animateColorAsState(
                                    targetValue = if (isSelected) ax.accent else ax.bgCard,
                                    animationSpec = tween(durationMillis = AstryxMotion.FAST_MS),
                                    label = "expenseCatBg",
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(AstryxRadius.full))
                                        .background(bgColor, RoundedCornerShape(AstryxRadius.full))
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) ax.accent else ax.border,
                                            shape = RoundedCornerShape(AstryxRadius.full),
                                        )
                                        .clickable { onSelectCategory(cat) }
                                        .padding(horizontal = 13.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = cat,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) ax.onAccent else ax.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Expense list or empty state
                val baseList = state.baseExpenses
                val filteredList = state.filteredExpenses
                when {
                    baseList.isEmpty() -> {
                        item(key = "empty_all") {
                            EmptyState(
                                title = "No expenses yet",
                                subtitle = "Tap + to log your first expense",
                                icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                                verticalPadding = 16.dp,
                            )
                        }
                    }

                    filteredList.isEmpty() -> {
                        item(key = "empty_filtered") {
                            EmptyState(
                                title = "No matching expenses",
                                subtitle = "Try adjusting your search or category filter",
                                icon = Icons.Rounded.SearchOff,
                                buttonLabel = "Clear Filter",
                                onAction = onClearFilters,
                            )
                        }
                    }

                    else -> {
                        val groups = state.groupedExpenses
                        groups.forEach { group ->
                            item(key = "group_header_${group.title}") {
                                ExpenseGroupHeader(group = group, symbol = symbol)
                            }
                            itemsIndexed(
                                items = group.expenses,
                                key = { _, e -> "expense_${e.id ?: e.hashCode()}_${group.title}" },
                            ) { index, expense ->
                                ExpenseCard(
                                    expense = expense,
                                    modifier = Modifier.entrance(index),
                                    currencySymbol = symbol,
                                    onTap = { onEditExpense(expense) },
                                    onDelete = { pendingDelete = expense },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { expense ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            title = { Text("Delete Expense") },
            text = { Text("Delete this ${expense.category} expense?") },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            },
            confirmButton = {
                AstryxButton(
                    label = "Delete",
                    variant = AstryxButtonVariant.DESTRUCTIVE,
                    size = AstryxButtonSize.SM,
                    customColor = ax.tone(AstryxTone.ERROR).solid,
                    onClick = {
                        pendingDelete = null
                        onDeleteExpense(expense)
                    },
                )
            },
        )
    }
}

@Composable
private fun ExpenseGroupHeader(
    group: ExpenseGroup,
    symbol: String,
) {
    val ax = LocalAstryxTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = group.title,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = ax.textSecondary,
            modifier = Modifier.weight(1f),
        )
        AstryxBadge(
            label = CurrencyHelper.format(group.total, symbol),
            tone = AstryxTone.ACCENT,
            isCompact = true,
        )
    }
}

@Composable
private fun InfoStatTile(
    label: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val ax = LocalAstryxTheme.current
    AstryxCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp),
        elevation = AstryxElevation.LOW,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(
                        color.copy(alpha = if (ax.isDark) 0.18f else 0.12f),
                        RoundedCornerShape(AstryxRadius.inner + 2.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                color = ax.textSecondary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = ax.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ExpenseCategoryDonutChart(
    categories: Map<String, Double>,
    total: Double,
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
    val textMeasurer = rememberTextMeasurer()
    val entries = categories.entries.toList()
    val safeTotal = if (total > 0.0) total else entries.sumOf { it.value }.coerceAtLeast(1.0)
    val gapSweepDegrees = if (entries.size > 1) 2.5f else 0f

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(3f)
                .fillMaxHeight(),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f),
            ) {
                val outerDiameter = size.minDimension
                val strokeWidth = outerDiameter * 0.34f
                val arcDiameter = outerDiameter - strokeWidth
                val topLeft = Offset((size.width - arcDiameter) / 2f, (size.height - arcDiameter) / 2f)
                val arcSize = Size(arcDiameter, arcDiameter)

                var startAngle = -90f
                entries.forEachIndexed { idx, (_, value) ->
                    val fraction = (value / safeTotal).coerceIn(0.0, 1.0).toFloat()
                    val fullSweep = 360f * fraction
                    val sweep = (fullSweep - gapSweepDegrees).coerceAtLeast(1f)
                    val sliceColor = palette[idx % palette.size]

                    drawArc(
                        color = sliceColor,
                        startAngle = startAngle + gapSweepDegrees / 2f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                    )

                    val percent = (fraction * 100f).roundToInt()
                    if (percent >= 6) {
                        val midRad = ((startAngle + fullSweep / 2f) * PI / 180.0)
                        val labelRadius = arcDiameter / 2f
                        val cx = size.width / 2f + (cos(midRad) * labelRadius).toFloat()
                        val cy = size.height / 2f + (sin(midRad) * labelRadius).toFloat()
                        val layoutResult = textMeasurer.measure(
                            text = "$percent%",
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        drawText(
                            textLayoutResult = layoutResult,
                            topLeft = Offset(
                                cx - layoutResult.size.width / 2f,
                                cy - layoutResult.size.height / 2f,
                            ),
                        )
                    }

                    startAngle += fullSweep
                }
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(2f),
            verticalArrangement = Arrangement.Center,
        ) {
            entries.take(6).forEachIndexed { index, (cat, _) ->
                Row(
                    modifier = Modifier.padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(palette[index % palette.size], CircleShape),
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                    Text(
                        text = cat,
                        fontSize = 12.sp,
                        color = ax.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun ExpenseTrendLineChart(
    trend: List<DailyExpenseTrend>,
    modifier: Modifier = Modifier,
) {
    val ax = LocalAstryxTheme.current
    val modelProducer = remember { CartesianChartModelProducer() }
    val values = remember(trend) {
        if (trend.size == 1) {
            listOf(trend.first().total, trend.first().total)
        } else {
            trend.map { it.total }
        }
    }

    LaunchedEffect(values) {
        if (values.isNotEmpty()) {
            modelProducer.runTransaction {
                lineSeries { series(values) }
            }
        }
    }

    val line = LineCartesianLayer.rememberLine(
        fill = LineCartesianLayer.LineFill.single(fill(ax.accent)),
        stroke = LineCartesianLayer.LineStroke.continuous(thickness = 2.5.dp),
        areaFill = LineCartesianLayer.AreaFill.single(fill(ax.accent.copy(alpha = 0.12f))),
        pointConnector = LineCartesianLayer.PointConnector.cubic(0.4f),
    )

    CartesianChartHost(
        chart = rememberCartesianChart(
            rememberLineCartesianLayer(
                lineProvider = LineCartesianLayer.LineProvider.series(line),
            ),
        ),
        modelProducer = modelProducer,
        modifier = modifier,
        animationSpec = null,
    )
}
