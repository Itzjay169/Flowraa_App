/// Reusable Flowra UI widgets built cleanly on top of Meta Astryx primitives.
/// TaskCard, ExpenseCard, StatCard, ChartCard, PrimaryButton,
/// EmptyState, SectionHeader, PermissionBanner, BudgetProgressBar, and AnimatedStatusBadge.
library;

import 'package:flutter/material.dart';
import 'package:flowra/design_system/astryx.dart';
import 'package:flowra/models/task.dart';
import 'package:flowra/models/expense.dart';
import 'package:flowra/utils/helpers.dart';

// ─── Task Card ──────────────────────────────────────────────────────────

class TaskCard extends StatelessWidget {
  final Task task;
  final VoidCallback? onTap;
  final VoidCallback? onComplete;
  final VoidCallback? onStart;
  final VoidCallback? onFocus;

  const TaskCard({
    super.key,
    required this.task,
    this.onTap,
    this.onComplete,
    this.onStart,
    this.onFocus,
  });

  AstryxTone _statusTone() {
    switch (task.status) {
      case 'Completed':
        return AstryxTone.success;
      case 'Running':
        return AstryxTone.info;
      case 'Missed':
        return AstryxTone.error;
      case 'Skipped':
        return AstryxTone.neutral;
      default:
        return AstryxTone.accent;
    }
  }

  AstryxTone _priorityTone() {
    switch (task.priority) {
      case 'Critical':
        return AstryxTone.error;
      case 'Important':
        return AstryxTone.warning;
      default:
        return AstryxTone.accent;
    }
  }

  IconData _statusIcon() {
    switch (task.status) {
      case 'Completed':
        return Icons.check_circle_rounded;
      case 'Running':
        return Icons.play_circle_rounded;
      case 'Missed':
        return Icons.cancel_rounded;
      case 'Skipped':
        return Icons.skip_next_rounded;
      default:
        return Icons.schedule_rounded;
    }
  }

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final statusTone = _statusTone();
    final statusColors = ax.tone(statusTone);

    return AstryxCard(
      margin: const EdgeInsets.symmetric(
        horizontal: AstryxSpacing.base,
        vertical: AstryxSpacing.xs + 1,
      ),
      padding: const EdgeInsets.all(AstryxSpacing.md + 2),
      elevation: task.isRunning ? AstryxElevation.low : AstryxElevation.none,
      customBorderColor: task.isRunning ? statusColors.border : null,
      onTap: onTap,
      child: Row(
        children: [
          // Crisp status indicator bar
          Container(
            width: 3.5,
            height: 50,
            decoration: BoxDecoration(
              color: statusColors.solid,
              borderRadius: BorderRadius.circular(AstryxRadius.full),
            ),
          ),
          const SizedBox(width: AstryxSpacing.md),
          // Task details column
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    if (task.isRunning) ...[
                      AstryxStatusDot(
                        tone: statusTone,
                        color: statusColors.solid,
                        isPulsing: true,
                        size: 7,
                      ),
                      const SizedBox(width: 6),
                    ],
                    Expanded(
                      child: Text(
                        task.title,
                        style: TextStyle(
                          fontSize: 15.5,
                          fontWeight: FontWeight.w600,
                          decoration: task.isCompleted
                              ? TextDecoration.lineThrough
                              : null,
                          color: task.isCompleted || task.isMissed
                              ? ax.textSecondary
                              : ax.textPrimary,
                        ),
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                      ),
                    ),
                    if (task.priority != 'Normal') ...[
                      const SizedBox(width: AstryxSpacing.sm),
                      AstryxBadge(
                        label: task.priority,
                        tone: _priorityTone(),
                        isCompact: true,
                      ),
                    ],
                  ],
                ),
                const SizedBox(height: AstryxSpacing.s6),
                Row(
                  children: [
                    Icon(
                      Icons.access_time_rounded,
                      size: 13.5,
                      color: ax.iconSecondary,
                    ),
                    const SizedBox(width: 4),
                    Text(
                      '${task.startTime} – ${task.endTime}',
                      style: TextStyle(
                        fontSize: 12.5,
                        fontWeight: FontWeight.w500,
                        color: ax.textSecondary,
                      ),
                    ),
                    if (task.subject != null) ...[
                      const SizedBox(width: AstryxSpacing.sm),
                      Flexible(
                        child: AstryxBadge(
                          label: task.subject!,
                          tone: AstryxTone.accent,
                          isCompact: true,
                        ),
                      ),
                    ],
                  ],
                ),
              ],
            ),
          ),
          const SizedBox(width: AstryxSpacing.xs),
          // Focus mode trigger
          if (onFocus != null && !task.isCompleted)
            IconButton(
              onPressed: onFocus,
              icon: const Icon(Icons.timer_rounded, size: 20),
              color: ax.accent,
              tooltip: 'Focus Mode',
              visualDensity: VisualDensity.compact,
            ),
          // Primary task action or status glyph
          if (task.isUpcoming && onStart != null)
            IconButton(
              onPressed: onStart,
              icon: const Icon(Icons.play_arrow_rounded),
              color: ax.tone(AstryxTone.info).solid,
              tooltip: 'Start Now',
              visualDensity: VisualDensity.compact,
            )
          else if (task.isRunning && onComplete != null)
            IconButton(
              onPressed: onComplete,
              icon: const Icon(Icons.check_rounded),
              color: ax.tone(AstryxTone.success).solid,
              tooltip: 'Mark Complete',
              visualDensity: VisualDensity.compact,
            )
          else
            Padding(
              padding: const EdgeInsets.only(left: 4),
              child: Icon(
                _statusIcon(),
                color: statusColors.solid,
                size: 22,
              ),
            ),
        ],
      ),
    );
  }
}

// ─── Expense Card ───────────────────────────────────────────────────────

class ExpenseCard extends StatelessWidget {
  final Expense expense;
  final String currencySymbol;
  final VoidCallback? onTap;
  final VoidCallback? onDelete;

  const ExpenseCard({
    super.key,
    required this.expense,
    this.currencySymbol = '₹',
    this.onTap,
    this.onDelete,
  });

  IconData _categoryIcon() {
    switch (expense.category) {
      case 'Food':
        return Icons.restaurant_rounded;
      case 'Travel':
        return Icons.directions_car_rounded;
      case 'College':
      case 'Education':
      case 'Books / Supplies':
        return Icons.school_rounded;
      case 'Recharge / Internet':
        return Icons.wifi_rounded;
      case 'Shopping':
        return Icons.shopping_bag_rounded;
      case 'Entertainment':
        return Icons.movie_rounded;
      case 'Health':
        return Icons.medical_services_rounded;
      default:
        return Icons.receipt_long_rounded;
    }
  }

  AstryxTone _categoryTone() {
    switch (expense.category) {
      case 'Food':
        return AstryxTone.orange;
      case 'Travel':
        return AstryxTone.blue;
      case 'College':
      case 'Education':
      case 'Books / Supplies':
        return AstryxTone.purple;
      case 'Recharge / Internet':
        return AstryxTone.teal;
      case 'Shopping':
        return AstryxTone.pink;
      case 'Entertainment':
        return AstryxTone.cyan;
      case 'Health':
        return AstryxTone.red;
      default:
        return AstryxTone.neutral;
    }
  }

  String _formattedDateAndTime() {
    try {
      final date = DateTimeHelper.parseDateFromDb(expense.date);
      if (expense.time != null && expense.time!.isNotEmpty) {
        return DateTimeHelper.formatDateTime(date, expense.time);
      }
      final created = DateTime.tryParse(expense.createdAt);
      if (created != null) {
        final combined = DateTime(
          date.year,
          date.month,
          date.day,
          created.hour,
          created.minute,
        );
        return DateTimeHelper.formatDateTime(combined);
      }
      return DateTimeHelper.formatDate(date);
    } catch (_) {
      return expense.date;
    }
  }

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final catColors = ax.tone(_categoryTone());
    final errColors = ax.tone(AstryxTone.error);

    return AstryxCard(
      margin: const EdgeInsets.symmetric(
        horizontal: AstryxSpacing.base,
        vertical: AstryxSpacing.xs,
      ),
      padding: const EdgeInsets.all(AstryxSpacing.md + 2),
      onTap: onTap,
      child: Row(
        children: [
          Container(
            width: 42,
            height: 42,
            decoration: BoxDecoration(
              color: catColors.muted,
              borderRadius: BorderRadius.circular(AstryxRadius.element),
              border: Border.all(color: catColors.border, width: 1.0),
            ),
            child: Icon(_categoryIcon(), color: catColors.icon, size: 20),
          ),
          const SizedBox(width: AstryxSpacing.md),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  expense.category,
                  style: TextStyle(
                    fontSize: 14.5,
                    fontWeight: FontWeight.w600,
                    color: ax.textPrimary,
                  ),
                ),
                if (expense.note != null && expense.note!.isNotEmpty) ...[
                  const SizedBox(height: 2),
                  Text(
                    expense.note!,
                    style: TextStyle(
                      fontSize: 12.5,
                      color: ax.textSecondary,
                    ),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                ],
                const SizedBox(height: 2),
                Text(
                  _formattedDateAndTime(),
                  style: TextStyle(
                    fontSize: 11,
                    color: ax.textSecondary.withValues(alpha: 0.8),
                  ),
                ),
              ],
            ),
          ),
          Column(
            crossAxisAlignment: CrossAxisAlignment.end,
            children: [
              Text(
                '$currencySymbol${expense.amount.toStringAsFixed(2)}',
                style: TextStyle(
                  fontSize: 15.5,
                  fontWeight: FontWeight.w700,
                  color: errColors.solid,
                ),
              ),
              if (expense.paymentMethod != null) ...[
                const SizedBox(height: 2),
                Text(
                  expense.paymentMethod!,
                  style: TextStyle(
                    fontSize: 11,
                    fontWeight: FontWeight.w500,
                    color: ax.textSecondary,
                  ),
                ),
              ],
            ],
          ),
          if (onDelete != null) ...[
            const SizedBox(width: 4),
            IconButton(
              onPressed: onDelete,
              icon: const Icon(Icons.delete_outline_rounded, size: 19),
              color: ax.iconSecondary,
              padding: EdgeInsets.zero,
              constraints: const BoxConstraints(minWidth: 32, minHeight: 32),
            ),
          ],
        ],
      ),
    );
  }
}

// ─── Stat Card ──────────────────────────────────────────────────────────

class StatCard extends StatelessWidget {
  final String title;
  final String value;
  final IconData icon;
  final Color? color;
  final String? subtitle;
  final VoidCallback? onTap;

  const StatCard({
    super.key,
    required this.title,
    required this.value,
    required this.icon,
    this.color,
    this.subtitle,
    this.onTap,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final cardColor = color ?? ax.accent;

    return AstryxCard(
      margin: const EdgeInsets.all(AstryxSpacing.xs),
      padding: const EdgeInsets.all(AstryxSpacing.base),
      elevation: AstryxElevation.low,
      onTap: onTap,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        mainAxisSize: MainAxisSize.min,
        children: [
          Container(
            width: 38,
            height: 38,
            decoration: BoxDecoration(
              color: cardColor.withValues(alpha: ax.isDark ? 0.18 : 0.12),
              borderRadius: BorderRadius.circular(AstryxRadius.element),
              border: Border.all(
                color: cardColor.withValues(alpha: 0.25),
                width: 1.0,
              ),
            ),
            child: Icon(icon, color: cardColor, size: 20),
          ),
          const SizedBox(height: AstryxSpacing.md),
          Text(
            value,
            style: TextStyle(
              fontSize: 22,
              fontWeight: FontWeight.w800,
              color: ax.textPrimary,
              letterSpacing: -0.5,
            ),
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
          ),
          const SizedBox(height: 2),
          Text(
            title,
            style: TextStyle(
              fontSize: 12.5,
              fontWeight: FontWeight.w500,
              color: ax.textSecondary,
            ),
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
          ),
          if (subtitle != null) ...[
            const SizedBox(height: 5),
            Text(
              subtitle!,
              style: TextStyle(
                fontSize: 11.5,
                color: cardColor,
                fontWeight: FontWeight.w600,
              ),
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
          ],
        ],
      ),
    );
  }
}

// ─── Chart Card ─────────────────────────────────────────────────────────

class ChartCard extends StatelessWidget {
  final String title;
  final Widget chart;
  final double height;
  final Widget? trailing;

  const ChartCard({
    super.key,
    required this.title,
    required this.chart,
    this.height = 200,
    this.trailing,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);

    return AstryxCard(
      margin: const EdgeInsets.symmetric(
        horizontal: AstryxSpacing.base,
        vertical: AstryxSpacing.sm,
      ),
      padding: const EdgeInsets.all(AstryxSpacing.base),
      elevation: AstryxElevation.low,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              Text(
                title,
                style: TextStyle(
                  fontSize: 15.5,
                  fontWeight: FontWeight.w700,
                  color: ax.textPrimary,
                ),
              ),
              if (trailing != null) trailing!,
            ],
          ),
          const SizedBox(height: AstryxSpacing.base),
          SizedBox(height: height, child: chart),
        ],
      ),
    );
  }
}

// ─── Primary Button ─────────────────────────────────────────────────────

class PrimaryButton extends StatelessWidget {
  final String label;
  final VoidCallback? onPressed;
  final IconData? icon;
  final bool isLoading;
  final Color? color;
  final bool isOutlined;

  const PrimaryButton({
    super.key,
    required this.label,
    this.onPressed,
    this.icon,
    this.isLoading = false,
    this.color,
    this.isOutlined = false,
  });

  @override
  Widget build(BuildContext context) {
    return AstryxButton(
      label: label,
      onPressed: onPressed,
      icon: icon,
      isLoading: isLoading,
      customColor: color,
      variant: isOutlined
          ? AstryxButtonVariant.secondary
          : AstryxButtonVariant.primary,
      size: AstryxButtonSize.md,
    );
  }
}

// ─── Empty State ────────────────────────────────────────────────────────

class EmptyState extends StatelessWidget {
  final String title;
  final String subtitle;
  final IconData icon;
  final String? buttonLabel;
  final VoidCallback? onAction;

  const EmptyState({
    super.key,
    required this.title,
    required this.subtitle,
    this.icon = Icons.inbox_rounded,
    this.buttonLabel,
    this.onAction,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);

    return Center(
      child: Padding(
        padding: const EdgeInsets.symmetric(
          horizontal: AstryxSpacing.xl,
          vertical: AstryxSpacing.xxl,
        ),
        child: ConstrainedBox(
          constraints: const BoxConstraints(maxWidth: 340),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Container(
                width: 68,
                height: 68,
                decoration: BoxDecoration(
                  color: ax.neutralFill,
                  borderRadius: BorderRadius.circular(AstryxRadius.container),
                  border: Border.all(color: ax.border, width: 1.0),
                ),
                child: Icon(icon, size: 32, color: ax.iconSecondary),
              ),
              const SizedBox(height: AstryxSpacing.base),
              Text(
                title,
                style: TextStyle(
                  fontSize: 17,
                  fontWeight: FontWeight.w700,
                  color: ax.textPrimary,
                ),
                textAlign: TextAlign.center,
              ),
              const SizedBox(height: AstryxSpacing.xs + 2),
              Text(
                subtitle,
                style: TextStyle(
                  fontSize: 13.5,
                  color: ax.textSecondary,
                  height: 1.4,
                ),
                textAlign: TextAlign.center,
              ),
              if (buttonLabel != null && onAction != null) ...[
                const SizedBox(height: AstryxSpacing.lg),
                PrimaryButton(label: buttonLabel!, onPressed: onAction),
              ],
            ],
          ),
        ),
      ),
    );
  }
}

// ─── Section Header ─────────────────────────────────────────────────────

class SectionHeader extends StatelessWidget {
  final String title;
  final String? actionLabel;
  final VoidCallback? onAction;
  final EdgeInsets? padding;

  const SectionHeader({
    super.key,
    required this.title,
    this.actionLabel,
    this.onAction,
    this.padding,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);

    return Padding(
      padding: padding ?? const EdgeInsets.fromLTRB(16, 22, 16, 8),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(
            title,
            style: TextStyle(
              fontSize: 17,
              fontWeight: FontWeight.w700,
              color: ax.textPrimary,
              letterSpacing: -0.2,
            ),
          ),
          if (actionLabel != null)
            TextButton(
              onPressed: onAction,
              child: Text(
                actionLabel!,
                style: TextStyle(
                  fontSize: 13.5,
                  fontWeight: FontWeight.w600,
                  color: ax.accent,
                ),
              ),
            ),
        ],
      ),
    );
  }
}

// ─── Permission Warning Banner ──────────────────────────────────────────

class PermissionBanner extends StatelessWidget {
  final bool showNotificationWarning;
  final bool showExactAlarmWarning;
  final VoidCallback? onFixNotification;
  final VoidCallback? onFixAlarm;

  const PermissionBanner({
    super.key,
    this.showNotificationWarning = false,
    this.showExactAlarmWarning = false,
    this.onFixNotification,
    this.onFixAlarm,
  });

  @override
  Widget build(BuildContext context) {
    if (!showNotificationWarning && !showExactAlarmWarning) {
      return const SizedBox.shrink();
    }

    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        if (showNotificationWarning)
          AstryxBanner(
            tone: AstryxTone.warning,
            icon: Icons.notifications_off_rounded,
            margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
            title: 'Notifications Disabled',
            description: 'You won\'t receive scheduled task reminders.',
            action: TextButton(
              onPressed: onFixNotification,
              child: const Text(
                'Enable',
                style: TextStyle(fontWeight: FontWeight.w700),
              ),
            ),
          ),
        if (showExactAlarmWarning)
          AstryxBanner(
            tone: AstryxTone.warning,
            icon: Icons.alarm_off_rounded,
            margin: const EdgeInsets.symmetric(horizontal: 16, vertical: 6),
            title: 'Exact Alarms Disabled',
            description: 'Reminders may be delayed by OS battery optimization.',
            action: TextButton(
              onPressed: onFixAlarm,
              child: const Text(
                'Fix',
                style: TextStyle(fontWeight: FontWeight.w700),
              ),
            ),
          ),
      ],
    );
  }
}

// ─── Budget Progress Bar ────────────────────────────────────────────────

class BudgetProgressBar extends StatelessWidget {
  final String label;
  final double spent;
  final double limit;
  final String currencySymbol;

  const BudgetProgressBar({
    super.key,
    required this.label,
    required this.spent,
    required this.limit,
    this.currencySymbol = '₹',
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final percentage = limit > 0 ? (spent / limit).clamp(0.0, 1.0) : 0.0;
    final isOver = spent > limit;
    final tone = isOver
        ? AstryxTone.error
        : percentage > 0.8
            ? AstryxTone.warning
            : AstryxTone.success;

    return AstryxCard(
      margin: const EdgeInsets.symmetric(
        horizontal: AstryxSpacing.base,
        vertical: AstryxSpacing.xs + 2,
      ),
      padding: const EdgeInsets.all(AstryxSpacing.base),
      elevation: AstryxElevation.low,
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          AstryxProgressBar(
            value: percentage,
            label: label,
            valueLabel:
                '$currencySymbol${spent.toStringAsFixed(0)} / $currencySymbol${limit.toStringAsFixed(0)}',
            tone: tone,
            height: 7,
            marks: const [
              AstryxProgressMark(
                position: 0.8,
                tooltip: '80% budget warning threshold',
              ),
            ],
          ),
          const SizedBox(height: AstryxSpacing.s6),
          Text(
            isOver
                ? 'Over budget by $currencySymbol${(spent - limit).toStringAsFixed(0)}'
                : '${(percentage * 100).toStringAsFixed(0)}% used — $currencySymbol${(limit - spent).toStringAsFixed(0)} remaining',
            style: TextStyle(fontSize: 11.5, color: ax.textSecondary),
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
          ),
        ],
      ),
    );
  }
}

// ─── Animated Status Badge ──────────────────────────────────────────────

class AnimatedStatusBadge extends StatelessWidget {
  final String status;
  final bool isCompact;

  const AnimatedStatusBadge({
    super.key,
    required this.status,
    this.isCompact = false,
  });

  @override
  Widget build(BuildContext context) {
    final (tone, icon) = switch (status) {
      'Completed' => (AstryxTone.success, Icons.check_circle_rounded),
      'Running' => (AstryxTone.info, Icons.play_circle_rounded),
      'Missed' => (AstryxTone.error, Icons.cancel_rounded),
      'Skipped' => (AstryxTone.neutral, Icons.skip_next_rounded),
      _ => (AstryxTone.accent, Icons.schedule_rounded),
    };

    return AstryxBadge(
      label: status,
      tone: tone,
      icon: icon,
      isCompact: isCompact,
    );
  }
}

// ─── Scrolling Button Label ──────────────────────────────────────────────

/// A button label that supports horizontal scrolling and auto-marquee when text
/// exceeds the available button width, ensuring full button names are always readable.
class ScrollingButtonLabel extends StatefulWidget {
  final String text;
  final TextStyle? style;
  final double maxWidth;
  final bool autoScroll;

  const ScrollingButtonLabel({
    super.key,
    required this.text,
    this.style,
    this.maxWidth = 100.0,
    this.autoScroll = true,
  });

  @override
  State<ScrollingButtonLabel> createState() => _ScrollingButtonLabelState();
}

class _ScrollingButtonLabelState extends State<ScrollingButtonLabel> {
  final ScrollController _scrollController = ScrollController();
  bool _isDisposed = false;

  @override
  void initState() {
    super.initState();
    final isTest = WidgetsBinding.instance.runtimeType.toString().contains('Test');
    if (widget.autoScroll && !isTest) {
      WidgetsBinding.instance.addPostFrameCallback((_) => _startAutoScrollLoop());
    }
  }

  Future<void> _startAutoScrollLoop() async {
    while (!_isDisposed && mounted) {
      await Future.delayed(const Duration(milliseconds: 1800));
      if (_isDisposed || !mounted || !_scrollController.hasClients) break;

      final maxScroll = _scrollController.position.maxScrollExtent;
      if (maxScroll <= 0) {
        await Future.delayed(const Duration(seconds: 2));
        continue;
      }

      final scrollDuration =
          Duration(milliseconds: (maxScroll * 45).clamp(800, 3000).toInt());
      try {
        if (!_scrollController.hasClients || _isDisposed || !mounted) break;
        await _scrollController.animateTo(
          maxScroll,
          duration: scrollDuration,
          curve: Curves.easeInOut,
        );
      } catch (_) {
        break;
      }

      if (_isDisposed || !mounted || !_scrollController.hasClients) break;
      await Future.delayed(const Duration(milliseconds: 1200));
      if (_isDisposed || !mounted || !_scrollController.hasClients) break;

      try {
        if (!_scrollController.hasClients || _isDisposed || !mounted) break;
        await _scrollController.animateTo(
          0,
          duration: scrollDuration,
          curve: Curves.easeInOut,
        );
      } catch (_) {
        break;
      }
    }
  }

  @override
  void dispose() {
    _isDisposed = true;
    _scrollController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return Tooltip(
      message: widget.text,
      waitDuration: const Duration(milliseconds: 500),
      child: ConstrainedBox(
        constraints: BoxConstraints(maxWidth: widget.maxWidth),
        child: SingleChildScrollView(
          controller: _scrollController,
          scrollDirection: Axis.horizontal,
          physics: const BouncingScrollPhysics(),
          child: Text(
            widget.text,
            style: widget.style,
            maxLines: 1,
            softWrap: false,
          ),
        ),
      ),
    );
  }
}
