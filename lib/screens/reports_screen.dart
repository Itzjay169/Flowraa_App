/// Reports screen with study and spending analytics — Astryx edition.
library;

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:fl_chart/fl_chart.dart';
import 'package:flowra/design_system/astryx.dart';
import 'package:flowra/providers/task_provider.dart';
import 'package:flowra/providers/expense_provider.dart';
import 'package:flowra/providers/settings_provider.dart';
import 'package:flowra/utils/helpers.dart';
import 'package:flowra/widgets/common_widgets.dart';

class ReportsScreen extends StatefulWidget {
  const ReportsScreen({super.key});

  @override
  State<ReportsScreen> createState() => _ReportsScreenState();
}

class _ReportsScreenState extends State<ReportsScreen>
    with SingleTickerProviderStateMixin {
  late TabController _tabController;
  int _selectedTab = 0;
  double _prevMonthTotal = 0;

  @override
  void initState() {
    super.initState();
    _tabController = TabController(length: 2, vsync: this);
    _tabController.addListener(() {
      if (!_tabController.indexIsChanging &&
          _selectedTab != _tabController.index) {
        setState(() => _selectedTab = _tabController.index);
      }
    });
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _loadData();
    });
  }

  @override
  void dispose() {
    _tabController.dispose();
    super.dispose();
  }

  Future<void> _loadData() async {
    final taskProvider = context.read<TaskProvider>();
    final expenseProvider = context.read<ExpenseProvider>();
    await taskProvider.loadTodayTasks();
    await expenseProvider.loadAll();
    _prevMonthTotal = await expenseProvider.getPreviousMonthTotal();
    if (mounted) setState(() {});
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(
        title: const Text('Reports'),
        bottom: PreferredSize(
          preferredSize: const Size.fromHeight(52),
          child: Padding(
            padding: const EdgeInsets.fromLTRB(
              AstryxSpacing.base,
              0,
              AstryxSpacing.base,
              AstryxSpacing.sm,
            ),
            child: AstryxSegmentedControl<int>(
              value: _selectedTab,
              onChanged: (idx) {
                setState(() => _selectedTab = idx);
                _tabController.animateTo(idx);
              },
              segments: const [
                AstryxSegment(
                  value: 0,
                  label: 'Schedule',
                  icon: Icons.calendar_month_rounded,
                ),
                AstryxSegment(
                  value: 1,
                  label: 'Money',
                  icon: Icons.payments_rounded,
                ),
              ],
            ),
          ),
        ),
      ),
      body: TabBarView(
        controller: _tabController,
        children: [
          _buildStudyReport(),
          _buildMoneyReport(),
        ],
      ),
    );
  }

  Widget _buildStudyReport() {
    final taskProvider = context.watch<TaskProvider>();
    final ax = AstryxThemeData.of(context);

    final planned = taskProvider.monthTotal;
    final completed = taskProvider.monthCompleted;
    final missed = taskProvider.monthStats['Missed'] ?? 0;
    final rate = planned > 0 ? (completed / planned * 100) : 0;

    return RefreshIndicator(
      onRefresh: _loadData,
      child: ListView(
        padding: const EdgeInsets.only(bottom: 32),
        children: [
          const SizedBox(height: AstryxSpacing.sm),
          // Stats grid
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 12),
            child: Column(
              children: [
                Row(
                  children: [
                    Expanded(
                      child: StatCard(
                        title: 'Planned',
                        value: '$planned',
                        icon: Icons.event_note_rounded,
                        color: ax.accent,
                      ),
                    ),
                    Expanded(
                      child: StatCard(
                        title: 'Completed',
                        value: '$completed',
                        icon: Icons.task_alt_rounded,
                        color: ax.tone(AstryxTone.success).solid,
                      ),
                    ),
                  ],
                ),
                Row(
                  children: [
                    Expanded(
                      child: StatCard(
                        title: 'Missed',
                        value: '$missed',
                        icon: Icons.cancel_rounded,
                        color: ax.tone(AstryxTone.error).solid,
                      ),
                    ),
                    Expanded(
                      child: StatCard(
                        title: 'Completion Rate',
                        value: '${rate.toStringAsFixed(0)}%',
                        icon: Icons.trending_up_rounded,
                        color: rate >= 70
                            ? ax.tone(AstryxTone.success).solid
                            : ax.tone(AstryxTone.warning).solid,
                      ),
                    ),
                  ],
                ),
                Row(
                  children: [
                    Expanded(
                      child: StatCard(
                        title: 'Current Streak',
                        value: '${taskProvider.currentStreak} Days',
                        icon: Icons.local_fire_department_rounded,
                        color: ax.tone(AstryxTone.orange).solid,
                        subtitle: 'Best: ${taskProvider.bestStreak} days',
                      ),
                    ),
                    Expanded(
                      child: StatCard(
                        title: 'Study Hours',
                        value:
                            '${taskProvider.totalStudyHours.toStringAsFixed(1)} hrs',
                        icon: Icons.timelapse_rounded,
                        color: ax.tone(AstryxTone.info).solid,
                      ),
                    ),
                  ],
                ),
              ],
            ),
          ),

          // Weekly bar chart
          ChartCard(
            title: 'This Week',
            height: 200,
            chart: _buildWeeklyStudyChart(taskProvider, ax),
          ),

          // Today stats summary card
          AstryxCard(
            margin: const EdgeInsets.symmetric(
              horizontal: AstryxSpacing.base,
              vertical: AstryxSpacing.sm,
            ),
            padding: const EdgeInsets.all(AstryxSpacing.lg),
            elevation: AstryxElevation.low,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  "Today's Summary",
                  style: TextStyle(
                    fontSize: 15.5,
                    fontWeight: FontWeight.w700,
                    color: ax.textPrimary,
                  ),
                ),
                const SizedBox(height: AstryxSpacing.md),
                _buildStatRow(
                  ax,
                  'Tasks planned',
                  '${taskProvider.todayTotal}',
                  ax.accent,
                ),
                _buildStatRow(
                  ax,
                  'Completed',
                  '${taskProvider.todayCompleted}',
                  ax.tone(AstryxTone.success).solid,
                ),
                _buildStatRow(
                  ax,
                  'Missed',
                  '${taskProvider.todayMissed}',
                  ax.tone(AstryxTone.error).solid,
                ),
                const Padding(
                  padding: EdgeInsets.symmetric(vertical: 10),
                  child: AstryxDivider(),
                ),
                _buildStatRow(
                  ax,
                  'Completion rate',
                  '${(taskProvider.todayCompletionRate * 100).toStringAsFixed(0)}%',
                  taskProvider.todayCompletionRate >= 0.7
                      ? ax.tone(AstryxTone.success).solid
                      : ax.tone(AstryxTone.warning).solid,
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildMoneyReport() {
    final expenseProvider = context.watch<ExpenseProvider>();
    final settings = context.watch<SettingsProvider>();
    final ax = AstryxThemeData.of(context);
    final symbol = settings.currencySymbol;

    final monthTotal = expenseProvider.monthTotal;
    final categories = expenseProvider.categoryTotals;
    final topCat = expenseProvider.topCategory;
    final dailyAvg = expenseProvider.dailyAverage;
    final budgetRem = expenseProvider.budgetRemaining;
    final hasBudget = settings.monthlyBudget > 0;

    String insight = '';
    if (categories.isNotEmpty && monthTotal > 0) {
      final topAmount = categories[topCat] ?? 0;
      final topPercent = (topAmount / monthTotal * 100).toStringAsFixed(0);
      insight =
          'You spent ${CurrencyHelper.format(topAmount, symbol)} on $topCat this month, which is $topPercent% of your total expenses.';
    }

    final diff = monthTotal - _prevMonthTotal;
    final diffPercent = _prevMonthTotal > 0
        ? ((diff / _prevMonthTotal) * 100).toStringAsFixed(0)
        : '0';

    return RefreshIndicator(
      onRefresh: _loadData,
      child: ListView(
        padding: const EdgeInsets.only(bottom: 32),
        children: [
          const SizedBox(height: AstryxSpacing.sm),
          Padding(
            padding: const EdgeInsets.symmetric(horizontal: 12),
            child: Column(
              children: [
                Row(
                  children: [
                    Expanded(
                      child: StatCard(
                        title: 'Monthly Total',
                        value:
                            CurrencyHelper.formatCompact(monthTotal, symbol),
                        icon: Icons.account_balance_wallet_rounded,
                        color: ax.tone(AstryxTone.error).solid,
                      ),
                    ),
                    Expanded(
                      child: StatCard(
                        title: 'Daily Average',
                        value: CurrencyHelper.format(dailyAvg, symbol),
                        icon: Icons.show_chart_rounded,
                        color: ax.tone(AstryxTone.orange).solid,
                      ),
                    ),
                  ],
                ),
                Row(
                  children: [
                    Expanded(
                      child: StatCard(
                        title: 'Top Category',
                        value: topCat,
                        icon: Icons.category_rounded,
                        color: ax.accent,
                      ),
                    ),
                    if (hasBudget)
                      Expanded(
                        child: StatCard(
                          title: 'Budget Left',
                          value: CurrencyHelper.format(
                              budgetRem.clamp(0, double.infinity), symbol),
                          icon: Icons.savings_rounded,
                          color: budgetRem >= 0
                              ? ax.tone(AstryxTone.success).solid
                              : ax.tone(AstryxTone.error).solid,
                          subtitle: budgetRem < 0 ? 'Over budget!' : null,
                        ),
                      ),
                  ],
                ),
              ],
            ),
          ),

          if (categories.isNotEmpty)
            ChartCard(
              title: 'Category Breakdown',
              height: 220,
              chart: _buildCategoryBarChart(categories, symbol, ax),
            ),

          if (_prevMonthTotal > 0)
            AstryxBanner(
              tone: diff > 0 ? AstryxTone.error : AstryxTone.success,
              icon: diff > 0
                  ? Icons.trending_up_rounded
                  : Icons.trending_down_rounded,
              margin: const EdgeInsets.symmetric(
                horizontal: AstryxSpacing.base,
                vertical: AstryxSpacing.xs + 2,
              ),
              title: diff > 0
                  ? 'Spending is up $diffPercent% vs last month'
                  : 'Spending is down ${diffPercent.replaceFirst('-', '')}% vs last month',
            ),

          if (insight.isNotEmpty)
            AstryxBanner(
              tone: AstryxTone.info,
              icon: Icons.lightbulb_rounded,
              margin: const EdgeInsets.symmetric(
                horizontal: AstryxSpacing.base,
                vertical: AstryxSpacing.xs + 2,
              ),
              title: 'Spending Insight',
              description: insight,
            ),
        ],
      ),
    );
  }

  Widget _buildWeeklyStudyChart(
    TaskProvider taskProvider,
    AstryxThemeData ax,
  ) {
    final weekDays = DateTimeHelper.getDaysInWeek(DateTime.now());

    return FutureBuilder<List<int>>(
      future: Future.wait(weekDays.map((d) async {
        final stats = await taskProvider.getTasksForDate(d);
        return stats.where((t) => t.isCompleted).length;
      })),
      builder: (context, snapshot) {
        final data = snapshot.data ?? List.filled(7, 0);

        return BarChart(
          BarChartData(
            gridData: const FlGridData(show: false),
            titlesData: FlTitlesData(
              bottomTitles: AxisTitles(
                sideTitles: SideTitles(
                  showTitles: true,
                  getTitlesWidget: (value, _) {
                    final labels = ['M', 'T', 'W', 'T', 'F', 'S', 'S'];
                    if (value.toInt() >= 0 && value.toInt() < 7) {
                      return Text(
                        labels[value.toInt()],
                        style: TextStyle(
                          fontSize: 12,
                          fontWeight: FontWeight.w600,
                          color: ax.textSecondary,
                        ),
                      );
                    }
                    return const SizedBox.shrink();
                  },
                ),
              ),
              leftTitles:
                  const AxisTitles(sideTitles: SideTitles(showTitles: false)),
              topTitles:
                  const AxisTitles(sideTitles: SideTitles(showTitles: false)),
              rightTitles:
                  const AxisTitles(sideTitles: SideTitles(showTitles: false)),
            ),
            borderData: FlBorderData(show: false),
            barGroups: List.generate(
              7,
              (i) => BarChartGroupData(
                x: i,
                barRods: [
                  BarChartRodData(
                    toY: data[i].toDouble(),
                    color: i == DateTime.now().weekday - 1
                        ? ax.accent
                        : ax.accent.withValues(alpha: 0.35),
                    width: 24,
                    borderRadius:
                        const BorderRadius.vertical(top: Radius.circular(6)),
                  ),
                ],
              ),
            ),
          ),
        );
      },
    );
  }

  Widget _buildCategoryBarChart(
    Map<String, double> categories,
    String symbol,
    AstryxThemeData ax,
  ) {
    final entries = categories.entries.toList();
    final colors = [
      ax.tone(AstryxTone.orange).solid,
      ax.tone(AstryxTone.blue).solid,
      ax.accent,
      ax.tone(AstryxTone.teal).solid,
      ax.tone(AstryxTone.pink).solid,
      ax.tone(AstryxTone.purple).solid,
      ax.tone(AstryxTone.error).solid,
      ax.textSecondary,
    ];

    return BarChart(
      BarChartData(
        gridData: const FlGridData(show: false),
        titlesData: FlTitlesData(
          bottomTitles: AxisTitles(
            sideTitles: SideTitles(
              showTitles: true,
              getTitlesWidget: (value, _) {
                if (value.toInt() >= 0 && value.toInt() < entries.length) {
                  final label = entries[value.toInt()].key;
                  return Padding(
                    padding: const EdgeInsets.only(top: 4),
                    child: Text(
                      label.length > 6 ? '${label.substring(0, 6)}..' : label,
                      style: TextStyle(fontSize: 10, color: ax.textSecondary),
                    ),
                  );
                }
                return const SizedBox.shrink();
              },
            ),
          ),
          leftTitles:
              const AxisTitles(sideTitles: SideTitles(showTitles: false)),
          topTitles:
              const AxisTitles(sideTitles: SideTitles(showTitles: false)),
          rightTitles:
              const AxisTitles(sideTitles: SideTitles(showTitles: false)),
        ),
        borderData: FlBorderData(show: false),
        barGroups: List.generate(
          entries.length,
          (i) => BarChartGroupData(
            x: i,
            barRods: [
              BarChartRodData(
                toY: entries[i].value,
                color: colors[i % colors.length],
                width: 20,
                borderRadius:
                    const BorderRadius.vertical(top: Radius.circular(6)),
              ),
            ],
          ),
        ),
        barTouchData: BarTouchData(
          touchTooltipData: BarTouchTooltipData(
            getTooltipItem: (group, groupIndex, rod, rodIndex) {
              return BarTooltipItem(
                '$symbol${rod.toY.toStringAsFixed(0)}',
                const TextStyle(
                    color: Colors.white, fontWeight: FontWeight.w600),
              );
            },
          ),
        ),
      ),
    );
  }

  Widget _buildStatRow(
    AstryxThemeData ax,
    String label,
    String value,
    Color color,
  ) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 4),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(label, style: TextStyle(fontSize: 14, color: ax.textSecondary)),
          Text(
            value,
            style: TextStyle(
                fontSize: 15, fontWeight: FontWeight.w700, color: color),
          ),
        ],
      ),
    );
  }
}
