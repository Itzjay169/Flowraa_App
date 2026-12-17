/// Home screen showing greeting, next task, today's summary,
/// quick actions, and task/expense stats — styled with Astryx components.
library;

import 'dart:async';
import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:flowra/design_system/astryx.dart';
import 'package:flowra/providers/task_provider.dart';
import 'package:flowra/providers/expense_provider.dart';
import 'package:flowra/providers/settings_provider.dart';
import 'package:flowra/providers/study_lock_provider.dart';
import 'package:flowra/utils/helpers.dart';
import 'package:flowra/widgets/common_widgets.dart';
import 'package:flowra/screens/study_focus_screen.dart';
import 'package:flowra/screens/study_lock_screen.dart';
import 'package:flowra/screens/add_edit_task_screen.dart';

class HomeScreen extends StatefulWidget {
  final VoidCallback onAddTask;
  final VoidCallback onAddExpense;

  const HomeScreen({
    super.key,
    required this.onAddTask,
    required this.onAddExpense,
  });

  @override
  State<HomeScreen> createState() => _HomeScreenState();
}

class _HomeScreenState extends State<HomeScreen> {
  Timer? _refreshTimer;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addPostFrameCallback((_) {
      _loadData();
    });
    _refreshTimer = Timer.periodic(const Duration(seconds: 30), (_) {
      _loadData();
    });
  }

  @override
  void dispose() {
    _refreshTimer?.cancel();
    super.dispose();
  }

  Future<void> _loadData() async {
    final taskProvider = context.read<TaskProvider>();
    final expenseProvider = context.read<ExpenseProvider>();
    await taskProvider.loadTodayTasks();
    await expenseProvider.loadAll();
  }

  @override
  Widget build(BuildContext context) {
    final settings = context.watch<SettingsProvider>();
    final ax = AstryxThemeData.of(context);

    return Scaffold(
      body: RefreshIndicator(
        onRefresh: _loadData,
        child: CustomScrollView(
          slivers: [
            // Editorial Astryx header
            SliverAppBar(
              expandedHeight: 112,
              floating: true,
              pinned: false,
              backgroundColor: ax.bgBody,
              flexibleSpace: FlexibleSpaceBar(
                background: SafeArea(
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(20, 14, 20, 8),
                    child: Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisAlignment: MainAxisAlignment.end,
                      children: [
                        Row(
                          children: [
                            Text(
                              DateTimeHelper.formatDate(DateTime.now())
                                  .toUpperCase(),
                              style: TextStyle(
                                fontSize: 11,
                                fontWeight: FontWeight.w700,
                                letterSpacing: 1.0,
                                color: ax.textSecondary,
                              ),
                            ),
                            const Spacer(),
                            const AstryxBadge(
                              label: 'Offline',
                              tone: AstryxTone.success,
                              showStatusDot: true,
                              isCompact: true,
                            ),
                          ],
                        ),
                        const SizedBox(height: 6),
                        Text(
                          DateTimeHelper.getGreeting(name: settings.userName),
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                          style: TextStyle(
                            fontSize: 27,
                            fontWeight: FontWeight.w800,
                            letterSpacing: -0.6,
                            color: ax.textPrimary,
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
              ),
            ),

            SliverToBoxAdapter(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  PermissionBanner(
                    showNotificationWarning:
                        !settings.hasNotificationPermission,
                    showExactAlarmWarning: !settings.hasExactAlarmPermission,
                    onFixNotification: () async {
                      final granted =
                          await settings.requestNotificationPermission();
                      if (granted && context.mounted) {
                        await context
                            .read<TaskProvider>()
                            .rescheduleAllNotifications();
                      }
                    },
                    onFixAlarm: () async {
                      final granted =
                          await settings.requestExactAlarmPermission();
                      if (granted && context.mounted) {
                        await context
                            .read<TaskProvider>()
                            .rescheduleAllNotifications();
                      }
                    },
                  ),

                  _buildStreakBanner(context),
                  _buildStudyLockCard(context),
                  _buildNextTaskCard(context),
                  _buildQuickActions(context),
                  _buildTodayStats(context),

                  const SectionHeader(title: "Today's Schedule"),
                  _buildTodayTasks(context),

                  const SizedBox(height: 96),
                ],
              ),
            ),
          ],
        ),
      ),
    );
  }

  Widget _buildStreakBanner(BuildContext context) {
    final taskProvider = context.watch<TaskProvider>();
    final ax = AstryxThemeData.of(context);
    final streak = taskProvider.currentStreak;
    final best = taskProvider.bestStreak;
    final hours = taskProvider.totalStudyHours;
    final tone = streak > 0 ? AstryxTone.orange : AstryxTone.accent;
    final tc = ax.tone(tone);

    return AstryxCard(
      margin: const EdgeInsets.symmetric(
        horizontal: AstryxSpacing.base,
        vertical: AstryxSpacing.xs + 2,
      ),
      padding: const EdgeInsets.all(AstryxSpacing.md + 2),
      variant: streak > 0
          ? AstryxCardVariant.tinted
          : AstryxCardVariant.defaultCard,
      tone: tone,
      elevation: AstryxElevation.low,
      child: Row(
        children: [
          Container(
            width: 42,
            height: 42,
            decoration: BoxDecoration(
              color: tc.muted,
              borderRadius: BorderRadius.circular(AstryxRadius.element),
              border: Border.all(color: tc.border, width: 1.0),
            ),
            child: Icon(
              streak > 0
                  ? Icons.local_fire_department_rounded
                  : Icons.bolt_rounded,
              color: tc.icon,
              size: 22,
            ),
          ),
          const SizedBox(width: AstryxSpacing.md),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  streak > 0
                      ? '$streak Day Study Streak! 🔥'
                      : 'Ignite Your Study Streak',
                  style: TextStyle(
                    fontSize: 14.5,
                    fontWeight: FontWeight.w700,
                    color: ax.textPrimary,
                  ),
                ),
                const SizedBox(height: 2),
                Text(
                  streak > 0
                      ? 'Best: $best days • ${hours.toStringAsFixed(1)}h studied'
                      : 'Complete your scheduled tasks to build consistency',
                  style: TextStyle(
                    fontSize: 12,
                    color: ax.textSecondary,
                  ),
                ),
              ],
            ),
          ),
          if (streak > 0)
            AstryxBadge(
              label: '${hours.toStringAsFixed(0)}h',
              tone: AstryxTone.orange,
              isCompact: true,
            ),
        ],
      ),
    );
  }

  Widget _buildStudyLockCard(BuildContext context) {
    StudyLockProvider? lockProvider;
    try {
      lockProvider = context.watch<StudyLockProvider>();
    } catch (_) {
      // Fallback if not available in isolated widget tests
    }

    final ax = AstryxThemeData.of(context);
    final isLockActive = lockProvider?.isLockActive ?? false;
    final blockedCount = lockProvider?.activeBlockedApps.length ?? 0;
    final masterEnabled = lockProvider?.masterEnabled ?? true;
    final remainingSecs = lockProvider?.remainingSeconds ?? 0;
    final sessionTitle = lockProvider?.currentTaskTitle ?? 'Study Session';

    final minutes = remainingSecs ~/ 60;
    final seconds = remainingSecs % 60;
    final timeStr =
        '${minutes.toString().padLeft(2, '0')}:${seconds.toString().padLeft(2, '0')}';

    final tone = isLockActive ? AstryxTone.purple : AstryxTone.accent;
    final tc = ax.tone(tone);

    return AstryxCard(
      margin: const EdgeInsets.symmetric(
        horizontal: AstryxSpacing.base,
        vertical: AstryxSpacing.xs + 2,
      ),
      padding: const EdgeInsets.all(AstryxSpacing.md + 2),
      variant: isLockActive
          ? AstryxCardVariant.tinted
          : AstryxCardVariant.defaultCard,
      tone: tone,
      elevation: AstryxElevation.low,
      onTap: () {
        Navigator.push(
          context,
          MaterialPageRoute(builder: (_) => const StudyLockScreen()),
        );
      },
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 42,
                height: 42,
                decoration: BoxDecoration(
                  color: tc.muted,
                  borderRadius: BorderRadius.circular(AstryxRadius.element),
                  border: Border.all(color: tc.border, width: 1.0),
                ),
                child: Icon(
                  isLockActive
                      ? Icons.lock_clock_rounded
                      : Icons.shield_rounded,
                  color: tc.icon,
                  size: 22,
                ),
              ),
              const SizedBox(width: AstryxSpacing.md),
              Expanded(
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Row(
                      children: [
                        Flexible(
                          child: Text(
                            isLockActive
                                ? 'Study Lock Active'
                                : 'Study Lock Distraction Shield',
                            maxLines: 1,
                            overflow: TextOverflow.ellipsis,
                            style: TextStyle(
                              fontSize: 14.5,
                              fontWeight: FontWeight.w700,
                              color: ax.textPrimary,
                            ),
                          ),
                        ),
                        if (isLockActive) ...[
                          const SizedBox(width: 6),
                          const AstryxStatusDot(
                            tone: AstryxTone.error,
                            isPulsing: true,
                          ),
                        ],
                      ],
                    ),
                    const SizedBox(height: 2),
                    Text(
                      isLockActive
                          ? 'Blocking distractions for: $sessionTitle'
                          : 'Block social apps & stay focused during study sessions',
                      style: TextStyle(fontSize: 12, color: ax.textSecondary),
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                    ),
                  ],
                ),
              ),
              const SizedBox(width: AstryxSpacing.xs),
              Icon(
                Icons.chevron_right_rounded,
                size: 18,
                color: ax.iconSecondary,
              ),
            ],
          ),
          const SizedBox(height: AstryxSpacing.md),
          Row(
            children: [
              AstryxBadge(
                label: masterEnabled ? 'Shield Active' : 'Shield Paused',
                tone: masterEnabled ? AstryxTone.success : AstryxTone.neutral,
                icon: masterEnabled
                    ? Icons.check_circle_rounded
                    : Icons.pause_circle_rounded,
                isCompact: true,
              ),
              const SizedBox(width: AstryxSpacing.sm),
              AstryxBadge(
                label: '$blockedCount apps locked',
                tone: AstryxTone.accent,
                isCompact: true,
              ),
              const Spacer(),
              if (isLockActive)
                Text(
                  timeStr,
                  style: TextStyle(
                    fontSize: 16,
                    fontWeight: FontWeight.w800,
                    color: tc.text,
                  ),
                )
              else
                Text(
                  'Manage →',
                  style: TextStyle(
                    fontSize: 12,
                    fontWeight: FontWeight.w700,
                    color: ax.accent,
                  ),
                ),
            ],
          ),
        ],
      ),
    );
  }

  Widget _buildNextTaskCard(BuildContext context) {
    final taskProvider = context.watch<TaskProvider>();
    final nextTask = taskProvider.nextTask;
    final ax = AstryxThemeData.of(context);

    if (nextTask == null) {
      final successColors = ax.tone(AstryxTone.success);
      return AstryxCard(
        margin: const EdgeInsets.symmetric(
          horizontal: AstryxSpacing.base,
          vertical: AstryxSpacing.xs + 2,
        ),
        padding: const EdgeInsets.all(AstryxSpacing.base + 2),
        elevation: AstryxElevation.low,
        child: Row(
          children: [
            Container(
              width: 44,
              height: 44,
              decoration: BoxDecoration(
                color: successColors.muted,
                borderRadius: BorderRadius.circular(AstryxRadius.element),
                border: Border.all(color: successColors.border, width: 1.0),
              ),
              child: Icon(
                Icons.check_circle_rounded,
                color: successColors.icon,
                size: 24,
              ),
            ),
            const SizedBox(width: AstryxSpacing.base),
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'All caught up!',
                    style: TextStyle(
                      fontSize: 15.5,
                      fontWeight: FontWeight.w700,
                      color: ax.textPrimary,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    'No upcoming tasks for now',
                    style: TextStyle(fontSize: 13, color: ax.textSecondary),
                  ),
                ],
              ),
            ),
          ],
        ),
      );
    }

    final countdown = DateTimeHelper.getCountdown(nextTask.startDateTime);
    final isRunning = nextTask.isRunning;
    final tone = isRunning ? AstryxTone.info : AstryxTone.accent;
    final tc = ax.tone(tone);

    return AstryxCard(
      margin: const EdgeInsets.symmetric(
        horizontal: AstryxSpacing.base,
        vertical: AstryxSpacing.sm,
      ),
      padding: const EdgeInsets.all(AstryxSpacing.lg),
      elevation: AstryxElevation.med,
      customBorderColor: tc.border,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              AstryxBadge(
                label: isRunning ? 'LIVE NOW' : 'NEXT UP',
                tone: tone,
                showStatusDot: true,
                isPulsing: isRunning,
                isCompact: true,
              ),
              const Spacer(),
              Text(
                countdown,
                style: TextStyle(
                  fontSize: 13.5,
                  fontWeight: FontWeight.w700,
                  color: tc.text,
                ),
              ),
            ],
          ),
          const SizedBox(height: AstryxSpacing.md),
          Text(
            nextTask.title,
            style: TextStyle(
              fontSize: 19,
              fontWeight: FontWeight.w700,
              color: ax.textPrimary,
              letterSpacing: -0.3,
            ),
            maxLines: 2,
            overflow: TextOverflow.ellipsis,
          ),
          const SizedBox(height: 4),
          Row(
            children: [
              Icon(Icons.access_time_rounded,
                  size: 14, color: ax.iconSecondary),
              const SizedBox(width: 5),
              Text(
                '${nextTask.startTime} – ${nextTask.endTime}',
                style: TextStyle(fontSize: 13.5, color: ax.textSecondary),
              ),
              if (nextTask.subject != null) ...[
                const SizedBox(width: AstryxSpacing.sm),
                AstryxBadge(
                  label: nextTask.subject!,
                  tone: AstryxTone.neutral,
                  isCompact: true,
                ),
              ],
            ],
          ),
          const SizedBox(height: AstryxSpacing.base),
          Row(
            children: [
              if (nextTask.isUpcoming)
                Expanded(
                  child: PrimaryButton(
                    label: 'Start Now',
                    icon: Icons.play_arrow_rounded,
                    onPressed: () {
                      context.read<TaskProvider>().startTask(nextTask.id!);
                    },
                  ),
                ),
              if (nextTask.isRunning)
                Expanded(
                  child: PrimaryButton(
                    label: 'Mark Complete',
                    icon: Icons.check_rounded,
                    color: ax.tone(AstryxTone.success).solid,
                    onPressed: () {
                      context.read<TaskProvider>().completeTask(nextTask.id!);
                    },
                  ),
                ),
              const SizedBox(width: AstryxSpacing.sm),
              AstryxCard(
                padding: const EdgeInsets.all(10),
                variant: AstryxCardVariant.muted,
                borderRadius: AstryxRadius.element,
                onTap: () {
                  Navigator.push(
                    context,
                    MaterialPageRoute(
                      builder: (_) => StudyFocusScreen(initialTask: nextTask),
                    ),
                  );
                },
                child: Icon(
                  Icons.timer_rounded,
                  size: 20,
                  color: ax.accent,
                ),
              ),
            ],
          ),
        ],
      ),
    );
  }

  Widget _buildQuickActions(BuildContext context) {
    final ax = AstryxThemeData.of(context);

    return Padding(
      padding: const EdgeInsets.symmetric(
        horizontal: AstryxSpacing.base,
        vertical: AstryxSpacing.sm,
      ),
      child: Row(
        children: [
          Expanded(
            child: _QuickActionTile(
              icon: Icons.add_task_rounded,
              label: 'Add Task',
              tone: AstryxTone.accent,
              onTap: widget.onAddTask,
            ),
          ),
          const SizedBox(width: AstryxSpacing.sm),
          Expanded(
            child: _QuickActionTile(
              icon: Icons.timer_rounded,
              label: 'Focus Timer',
              tone: AstryxTone.blue,
              onTap: () {
                Navigator.push(
                  context,
                  MaterialPageRoute(builder: (_) => const StudyFocusScreen()),
                );
              },
            ),
          ),
          const SizedBox(width: AstryxSpacing.sm),
          Expanded(
            child: _QuickActionTile(
              icon: Icons.shield_rounded,
              label: 'Study Lock',
              tone: AstryxTone.purple,
              onTap: () {
                Navigator.push(
                  context,
                  MaterialPageRoute(builder: (_) => const StudyLockScreen()),
                );
              },
            ),
          ),
          const SizedBox(width: AstryxSpacing.sm),
          Expanded(
            child: _QuickActionTile(
              icon: Icons.add_card_rounded,
              label: 'Add Expense',
              tone: AstryxTone.red,
              customColor: ax.tone(AstryxTone.error).solid,
              onTap: widget.onAddExpense,
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildTodayStats(BuildContext context) {
    final taskProvider = context.watch<TaskProvider>();
    final expenseProvider = context.watch<ExpenseProvider>();
    final settings = context.watch<SettingsProvider>();
    final ax = AstryxThemeData.of(context);
    final symbol = settings.currencySymbol;

    return Padding(
      padding: const EdgeInsets.symmetric(horizontal: AstryxSpacing.md),
      child: Row(
        children: [
          Expanded(
            child: StatCard(
              title: 'Tasks Done',
              value:
                  '${taskProvider.todayCompleted}/${taskProvider.todayTotal}',
              icon: Icons.task_alt_rounded,
              color: ax.tone(AstryxTone.success).solid,
              subtitle: taskProvider.todayTotal > 0
                  ? '${(taskProvider.todayCompletionRate * 100).toStringAsFixed(0)}% complete'
                  : null,
            ),
          ),
          Expanded(
            child: StatCard(
              title: "Today's Spend",
              value: CurrencyHelper.formatCompact(
                  expenseProvider.todayTotal, symbol),
              icon: Icons.payments_rounded,
              color: ax.tone(AstryxTone.orange).solid,
              subtitle:
                  'Month: ${CurrencyHelper.formatCompact(expenseProvider.monthTotal, symbol)}',
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildTodayTasks(BuildContext context) {
    final taskProvider = context.watch<TaskProvider>();

    if (taskProvider.isLoading) {
      return const Center(
        child: Padding(
          padding: EdgeInsets.all(AstryxSpacing.xxl),
          child: CircularProgressIndicator(),
        ),
      );
    }

    if (taskProvider.todayTasks.isEmpty) {
      return EmptyState(
        title: 'No tasks today',
        subtitle: 'Tap + to add your first study session',
        icon: Icons.event_note_rounded,
        buttonLabel: 'Add Task',
        onAction: widget.onAddTask,
      );
    }

    final taskProv = context.read<TaskProvider>();

    return Column(
      children: taskProvider.todayTasks
          .map(
            (task) => TaskCard(
              task: task,
              onTap: () {
                Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (_) => AddEditTaskScreen(task: task),
                  ),
                ).then((_) {
                  if (!mounted) return;
                  taskProv.loadTodayTasks();
                });
              },
              onFocus: () {
                Navigator.push(
                  context,
                  MaterialPageRoute(
                    builder: (_) => StudyFocusScreen(initialTask: task),
                  ),
                ).then((_) {
                  if (!mounted) return;
                  taskProv.loadTodayTasks();
                });
              },
              onStart: task.isUpcoming
                  ? () => taskProv.startTask(task.id!)
                  : null,
              onComplete: task.isRunning
                  ? () => taskProv.completeTask(task.id!)
                  : null,
            ),
          )
          .toList(),
    );
  }
}

class _QuickActionTile extends StatelessWidget {
  final IconData icon;
  final String label;
  final AstryxTone tone;
  final Color? customColor;
  final VoidCallback onTap;

  const _QuickActionTile({
    required this.icon,
    required this.label,
    required this.tone,
    this.customColor,
    required this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final tc = ax.tone(tone);
    final iconColor = customColor ?? tc.icon;

    return AstryxCard(
      padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 12),
      elevation: AstryxElevation.low,
      onTap: onTap,
      child: Column(
        mainAxisSize: MainAxisSize.min,
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Container(
            width: 36,
            height: 36,
            decoration: BoxDecoration(
              color: tc.muted,
              borderRadius: BorderRadius.circular(AstryxRadius.element),
            ),
            child: Icon(icon, color: iconColor, size: 19),
          ),
          const SizedBox(height: AstryxSpacing.sm),
          Text(
            label,
            textAlign: TextAlign.center,
            maxLines: 2,
            overflow: TextOverflow.ellipsis,
            style: TextStyle(
              fontSize: 12,
              fontWeight: FontWeight.w600,
              color: ax.textPrimary,
              height: 1.2,
            ),
          ),
        ],
      ),
    );
  }
}
