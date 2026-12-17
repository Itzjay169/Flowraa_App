/// Expenses screen with expense list, category breakdown, and charts — Astryx edition.
library;

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:fl_chart/fl_chart.dart';
import 'package:flowra/design_system/astryx.dart';
import 'package:flowra/models/expense.dart';
import 'package:flowra/providers/expense_provider.dart';
import 'package:flowra/providers/settings_provider.dart';
import 'package:flowra/screens/add_edit_expense_screen.dart';
import 'package:flowra/utils/constants.dart';
import 'package:flowra/utils/helpers.dart';
import 'package:flowra/widgets/common_widgets.dart';

class ExpensesScreen extends StatefulWidget {
  const ExpensesScreen({super.key});

  @override
  State<ExpensesScreen> createState() => _ExpensesScreenState();
}

class _ExpensesScreenState extends State<ExpensesScreen> {
  final _searchController = TextEditingController();
  String _searchQuery = '';
  String _selectedCategory = 'All';
  ExpenseGroupBy _groupBy = ExpenseGroupBy.day;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      context.read<ExpenseProvider>().loadAll();
    });
  }

  @override
  void dispose() {
    _searchController.dispose();
    super.dispose();
  }

  Widget _buildGroupSegmentedControl() {
    return Padding(
      padding: const EdgeInsets.symmetric(
        horizontal: AstryxSpacing.base,
        vertical: AstryxSpacing.xs,
      ),
      child: AstryxSegmentedControl<ExpenseGroupBy>(
        value: _groupBy,
        onChanged: (val) => setState(() => _groupBy = val),
        segments: const [
          AstryxSegment(
            value: ExpenseGroupBy.day,
            label: 'Day',
            icon: Icons.calendar_view_day_rounded,
          ),
          AstryxSegment(
            value: ExpenseGroupBy.week,
            label: 'Week',
            icon: Icons.calendar_view_week_rounded,
          ),
          AstryxSegment(
            value: ExpenseGroupBy.month,
            label: 'Month',
            icon: Icons.calendar_view_month_rounded,
          ),
        ],
      ),
    );
  }

  Widget _buildGroupHeader(
    ExpenseGroup group,
    String symbol,
    AstryxThemeData ax,
  ) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(16, 14, 16, 6),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Expanded(
            child: Text(
              group.title,
              style: TextStyle(
                fontSize: 13,
                fontWeight: FontWeight.w700,
                color: ax.textSecondary,
              ),
            ),
          ),
          AstryxBadge(
            label: CurrencyHelper.format(group.total, symbol),
            tone: AstryxTone.accent,
            isCompact: true,
          ),
        ],
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final expenseProvider = context.watch<ExpenseProvider>();
    final settings = context.watch<SettingsProvider>();
    final ax = AstryxThemeData.of(context);
    final symbol = settings.currencySymbol;

    return Scaffold(
      appBar: AppBar(
        title: const Text('Expenses'),
      ),
      body: RefreshIndicator(
        onRefresh: () => expenseProvider.loadAll(),
        child: CustomScrollView(
          slivers: [
            // Summary cards
            SliverToBoxAdapter(
              child: Padding(
                padding: const EdgeInsets.symmetric(horizontal: 12),
                child: Row(
                  children: [
                    Expanded(
                      child: StatCard(
                        title: 'Today',
                        value: CurrencyHelper.format(
                            expenseProvider.todayTotal, symbol),
                        icon: Icons.today_rounded,
                        color: ax.tone(AstryxTone.orange).solid,
                      ),
                    ),
                    Expanded(
                      child: StatCard(
                        title: 'This Month',
                        value: CurrencyHelper.formatCompact(
                            expenseProvider.monthTotal, symbol),
                        icon: Icons.calendar_month_rounded,
                        color: ax.tone(AstryxTone.error).solid,
                      ),
                    ),
                  ],
                ),
              ),
            ),

            // Budget progress
            if (settings.monthlyBudget > 0)
              SliverToBoxAdapter(
                child: BudgetProgressBar(
                  label: 'Monthly Budget',
                  spent: expenseProvider.monthTotal,
                  limit: settings.monthlyBudget,
                  currencySymbol: symbol,
                ),
              ),

            // Category pie chart
            if (expenseProvider.categoryTotals.isNotEmpty)
              SliverToBoxAdapter(
                child: ChartCard(
                  title: 'By Category',
                  height: 220,
                  chart: _buildPieChart(
                    expenseProvider.categoryTotals,
                    expenseProvider.monthTotal,
                    ax,
                  ),
                ),
              ),

            // Spending trend
            if (expenseProvider.dailyTrend.isNotEmpty)
              SliverToBoxAdapter(
                child: ChartCard(
                  title: 'Last 30 Days Trend',
                  height: 180,
                  chart: _buildTrendChart(
                      expenseProvider.dailyTrend, ax, symbol),
                ),
              ),

            // Top stats
            if (expenseProvider.categoryTotals.isNotEmpty)
              SliverToBoxAdapter(
                child: Padding(
                  padding:
                      const EdgeInsets.symmetric(horizontal: 16, vertical: 8),
                  child: Row(
                    children: [
                      Expanded(
                        child: _InfoTile(
                          label: 'Top Category',
                          value: expenseProvider.topCategory,
                          icon: Icons.category_rounded,
                          color: ax.accent,
                        ),
                      ),
                      const SizedBox(width: 12),
                      Expanded(
                        child: _InfoTile(
                          label: 'Most Expensive Day',
                          value: expenseProvider.getMostExpensiveDay(),
                          icon: Icons.trending_up_rounded,
                          color: ax.tone(AstryxTone.error).solid,
                        ),
                      ),
                    ],
                  ),
                ),
              ),

            // Header with search & category filter
            SliverToBoxAdapter(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  const SectionHeader(title: 'Expenses'),
                  _buildGroupSegmentedControl(),
                  const SizedBox(height: AstryxSpacing.xs),
                  // Search bar
                  Padding(
                    padding:
                        const EdgeInsets.symmetric(horizontal: 16, vertical: 4),
                    child: TextField(
                      controller: _searchController,
                      decoration: InputDecoration(
                        hintText: 'Search expenses...',
                        prefixIcon: const Icon(Icons.search_rounded, size: 20),
                        suffixIcon: _searchQuery.isNotEmpty
                            ? IconButton(
                                icon: const Icon(Icons.clear_rounded, size: 18),
                                onPressed: () {
                                  _searchController.clear();
                                  setState(() => _searchQuery = '');
                                },
                              )
                            : null,
                        contentPadding: const EdgeInsets.symmetric(
                            horizontal: 12, vertical: 10),
                      ),
                      onChanged: (v) => setState(() => _searchQuery = v.trim()),
                    ),
                  ),
                  // Category pills
                  SingleChildScrollView(
                    scrollDirection: Axis.horizontal,
                    physics: const BouncingScrollPhysics(),
                    padding:
                        const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
                    child: Row(
                      children:
                          ['All', ...AppConstants.expenseCategories].map((cat) {
                        final isSelected = _selectedCategory == cat;
                        return Padding(
                          padding: const EdgeInsets.only(right: 6),
                          child: GestureDetector(
                            onTap: () =>
                                setState(() => _selectedCategory = cat),
                            child: AnimatedContainer(
                              duration: AstryxMotion.fast,
                              curve: AstryxMotion.standard,
                              padding: const EdgeInsets.symmetric(
                                horizontal: 13,
                                vertical: 7,
                              ),
                              decoration: BoxDecoration(
                                color: isSelected ? ax.accent : ax.bgCard,
                                borderRadius:
                                    BorderRadius.circular(AstryxRadius.full),
                                border: Border.all(
                                  color: isSelected ? ax.accent : ax.border,
                                  width: 1.0,
                                ),
                              ),
                              child: Text(
                                cat,
                                style: TextStyle(
                                  fontSize: 12.5,
                                  fontWeight: isSelected
                                      ? FontWeight.w700
                                      : FontWeight.w500,
                                  color: isSelected
                                      ? ax.onAccent
                                      : ax.textSecondary,
                                ),
                              ),
                            ),
                          ),
                        );
                      }).toList(),
                    ),
                  ),
                ],
              ),
            ),

            // Expense list grouped by Day, Week, or Month
            () {
              final allExpenses = expenseProvider.allExpenses.isNotEmpty
                  ? expenseProvider.allExpenses
                  : expenseProvider.monthExpenses;
              final filtered = allExpenses.where((e) {
                final matchesCategory =
                    _selectedCategory == 'All' || e.category == _selectedCategory;
                final matchesQuery = _searchQuery.isEmpty ||
                    e.category
                        .toLowerCase()
                        .contains(_searchQuery.toLowerCase()) ||
                    (e.note != null &&
                        e.note!
                            .toLowerCase()
                            .contains(_searchQuery.toLowerCase()));
                return matchesCategory && matchesQuery;
              }).toList();

              if (allExpenses.isEmpty) {
                return const SliverToBoxAdapter(
                  child: EmptyState(
                    title: 'No expenses yet',
                    subtitle: 'Tap + to log your first expense',
                    icon: Icons.receipt_long_rounded,
                  ),
                );
              }

              if (filtered.isEmpty) {
                return SliverToBoxAdapter(
                  child: EmptyState(
                    title: 'No matching expenses',
                    subtitle: 'Try adjusting your search or category filter',
                    icon: Icons.search_off_rounded,
                    buttonLabel: 'Clear Filter',
                    onAction: () {
                      _searchController.clear();
                      setState(() {
                        _searchQuery = '';
                        _selectedCategory = 'All';
                      });
                    },
                  ),
                );
              }

              final groups = expenseProvider.groupExpenses(filtered, _groupBy);
              final items = <Widget>[];
              for (final group in groups) {
                items.add(_buildGroupHeader(group, symbol, ax));
                for (final expense in group.expenses) {
                  items.add(ExpenseCard(
                    expense: expense,
                    currencySymbol: symbol,
                    onTap: () => _editExpense(expense),
                    onDelete: () => _deleteExpense(expense),
                  ));
                }
              }

              return SliverList(
                delegate: SliverChildBuilderDelegate(
                  (context, index) {
                    if (index >= items.length) return null;
                    return items[index];
                  },
                  childCount: items.length,
                ),
              );
            }(),

            const SliverToBoxAdapter(child: SizedBox(height: 100)),
          ],
        ),
      ),
      floatingActionButton: FloatingActionButton(
        onPressed: _addExpense,
        child: const Icon(Icons.add_rounded),
      ),
    );
  }

  Widget _buildPieChart(
    Map<String, double> categories,
    double total,
    AstryxThemeData ax,
  ) {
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

    final sections = <PieChartSectionData>[];
    int i = 0;
    for (final entry in categories.entries) {
      final percent = total > 0 ? (entry.value / total * 100) : 0;
      sections.add(PieChartSectionData(
        color: colors[i % colors.length],
        value: entry.value,
        title: '${percent.toStringAsFixed(0)}%',
        titleStyle: const TextStyle(
            fontSize: 11, fontWeight: FontWeight.w700, color: Colors.white),
        radius: 54,
        titlePositionPercentageOffset: 0.56,
      ));
      i++;
    }

    return Row(
      children: [
        Expanded(
          flex: 3,
          child: PieChart(
            PieChartData(
              sections: sections,
              centerSpaceRadius: 34,
              sectionsSpace: 2,
            ),
          ),
        ),
        const SizedBox(width: 16),
        Expanded(
          flex: 2,
          child: Column(
            mainAxisAlignment: MainAxisAlignment.center,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              for (int j = 0; j < categories.length && j < 6; j++)
                Padding(
                  padding: const EdgeInsets.only(bottom: 6),
                  child: Row(
                    children: [
                      Container(
                        width: 9,
                        height: 9,
                        decoration: BoxDecoration(
                          color: colors[j % colors.length],
                          shape: BoxShape.circle,
                        ),
                      ),
                      const SizedBox(width: 7),
                      Expanded(
                        child: Text(
                          categories.keys.elementAt(j),
                          style: TextStyle(fontSize: 12, color: ax.textPrimary),
                          overflow: TextOverflow.ellipsis,
                        ),
                      ),
                    ],
                  ),
                ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildTrendChart(
      List<Map<String, dynamic>> trend, AstryxThemeData ax, String symbol) {
    if (trend.isEmpty) return const SizedBox.shrink();

    final spots = <FlSpot>[];
    for (int i = 0; i < trend.length; i++) {
      spots.add(FlSpot(i.toDouble(), (trend[i]['total'] as num).toDouble()));
    }

    return LineChart(
      LineChartData(
        gridData: const FlGridData(show: false),
        titlesData: const FlTitlesData(show: false),
        borderData: FlBorderData(show: false),
        lineBarsData: [
          LineChartBarData(
            spots: spots,
            isCurved: true,
            color: ax.accent,
            barWidth: 2.5,
            isStrokeCapRound: true,
            dotData: const FlDotData(show: false),
            belowBarData: BarAreaData(
              show: true,
              color: ax.accent.withValues(alpha: 0.12),
            ),
          ),
        ],
        lineTouchData: LineTouchData(
          touchTooltipData: LineTouchTooltipData(
            getTooltipItems: (touchedSpots) {
              return touchedSpots.map((spot) {
                return LineTooltipItem(
                  '$symbol${spot.y.toStringAsFixed(0)}',
                  const TextStyle(
                      color: Colors.white, fontWeight: FontWeight.w600),
                );
              }).toList();
            },
          ),
        ),
      ),
    );
  }

  Future<void> _addExpense() async {
    final result = await Navigator.push<bool>(
      context,
      MaterialPageRoute(builder: (_) => const AddEditExpenseScreen()),
    );
    if (result == true && mounted) {
      context.read<ExpenseProvider>().loadAll();
    }
  }

  Future<void> _editExpense(Expense expense) async {
    final result = await Navigator.push<bool>(
      context,
      MaterialPageRoute(
          builder: (_) => AddEditExpenseScreen(expense: expense)),
    );
    if (result == true && mounted) {
      context.read<ExpenseProvider>().loadAll();
    }
  }

  Future<void> _deleteExpense(Expense expense) async {
    final ax = AstryxThemeData.of(context);
    final confirmed = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Delete Expense'),
        content: Text('Delete this ${expense.category} expense?'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx, false),
            child: const Text('Cancel'),
          ),
          AstryxButton(
            label: 'Delete',
            variant: AstryxButtonVariant.destructive,
            size: AstryxButtonSize.sm,
            customColor: ax.tone(AstryxTone.error).solid,
            onPressed: () => Navigator.pop(ctx, true),
          ),
        ],
      ),
    );
    if (confirmed == true && mounted) {
      await context.read<ExpenseProvider>().deleteExpense(expense.id!);
    }
  }
}

class _InfoTile extends StatelessWidget {
  final String label;
  final String value;
  final IconData icon;
  final Color color;

  const _InfoTile({
    required this.label,
    required this.value,
    required this.icon,
    required this.color,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);

    return AstryxCard(
      padding: const EdgeInsets.all(AstryxSpacing.md + 2),
      elevation: AstryxElevation.low,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            width: 32,
            height: 32,
            decoration: BoxDecoration(
              color: color.withValues(alpha: ax.isDark ? 0.18 : 0.12),
              borderRadius: BorderRadius.circular(AstryxRadius.inner + 2),
            ),
            child: Icon(icon, color: color, size: 17),
          ),
          const SizedBox(height: AstryxSpacing.sm + 2),
          Text(
            label,
            style: TextStyle(fontSize: 12, color: ax.textSecondary),
          ),
          const SizedBox(height: 2),
          Text(
            value,
            style: TextStyle(
              fontSize: 15,
              fontWeight: FontWeight.w700,
              color: ax.textPrimary,
            ),
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
          ),
        ],
      ),
    );
  }
}
