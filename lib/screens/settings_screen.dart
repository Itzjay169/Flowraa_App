/// Settings screen with Astryx grouped sections and live Astryx palette switcher.
library;

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:url_launcher/url_launcher.dart';
import 'package:flowra/design_system/astryx.dart';
import 'package:flowra/providers/settings_provider.dart';
import 'package:flowra/providers/task_provider.dart';
import 'package:flowra/providers/expense_provider.dart';
import 'package:flowra/services/database_service.dart';
import 'package:flowra/services/export_service.dart';
import 'package:flowra/screens/donation_screen.dart';
import 'package:flowra/screens/study_lock_screen.dart';
import 'package:flowra/services/app_version_service.dart';
import 'package:flowra/utils/constants.dart';
import 'package:flowra/utils/helpers.dart';

class SettingsScreen extends StatelessWidget {
  const SettingsScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final settings = context.watch<SettingsProvider>();
    final ax = AstryxThemeData.of(context);
    final isDark = ax.isDark;
    final successColor = ax.tone(AstryxTone.success).solid;
    final warningColor = ax.tone(AstryxTone.warning).solid;
    final errorColor = ax.tone(AstryxTone.error).solid;

    return Scaffold(
      appBar: AppBar(title: const Text('Settings')),
      body: ListView(
        padding: const EdgeInsets.fromLTRB(
          AstryxSpacing.base,
          AstryxSpacing.sm,
          AstryxSpacing.base,
          40,
        ),
        children: [
          // ─── Notifications ──────────────────────────────────────
          const _SectionTitle('Notifications'),
          AstryxCard(
            padding: EdgeInsets.zero,
            elevation: AstryxElevation.low,
            child: Column(
              children: [
                AstryxItem(
                  icon: Icons.notifications_rounded,
                  iconColor: settings.hasNotificationPermission
                      ? successColor
                      : warningColor,
                  title: 'Notification Permission',
                  subtitle: settings.hasNotificationPermission
                      ? 'Enabled'
                      : 'Disabled — tap to enable',
                  trailing: AstryxBadge(
                    label:
                        settings.hasNotificationPermission ? 'Enabled' : 'Fix',
                    tone: settings.hasNotificationPermission
                        ? AstryxTone.success
                        : AstryxTone.warning,
                    isCompact: true,
                  ),
                  onTap: () async {
                    if (!settings.hasNotificationPermission) {
                      final granted =
                          await settings.requestNotificationPermission();
                      if (granted && context.mounted) {
                        await context
                            .read<TaskProvider>()
                            .rescheduleAllNotifications();
                      }
                    }
                  },
                ),
                const AstryxDivider(indent: 62),
                AstryxItem(
                  icon: Icons.alarm_rounded,
                  iconColor: settings.hasExactAlarmPermission
                      ? successColor
                      : warningColor,
                  title: 'Exact Alarm Permission',
                  subtitle: settings.hasExactAlarmPermission
                      ? 'Allowed'
                      : 'Not allowed — reminders may be delayed',
                  trailing: AstryxBadge(
                    label:
                        settings.hasExactAlarmPermission ? 'Allowed' : 'Fix',
                    tone: settings.hasExactAlarmPermission
                        ? AstryxTone.success
                        : AstryxTone.warning,
                    isCompact: true,
                  ),
                  onTap: () async {
                    if (!settings.hasExactAlarmPermission) {
                      final granted =
                          await settings.requestExactAlarmPermission();
                      if (granted && context.mounted) {
                        await context
                            .read<TaskProvider>()
                            .rescheduleAllNotifications();
                      }
                    }
                  },
                ),
                const AstryxDivider(indent: 62),
                AstryxItem(
                  icon: Icons.alarm_add_rounded,
                  title: 'Pre-alert before tasks',
                  subtitle: '${settings.preAlertMinutes} minutes before start time',
                  onTap: () =>
                      settings.setPreAlertEnabled(!settings.preAlertEnabled),
                  trailing: Switch.adaptive(
                    value: settings.preAlertEnabled,
                    onChanged: (v) => settings.setPreAlertEnabled(v),
                  ),
                ),
                if (settings.preAlertEnabled) ...[
                  const AstryxDivider(indent: 62),
                  Padding(
                    padding: const EdgeInsets.all(AstryxSpacing.md),
                    child: DropdownButtonFormField<int>(
                      initialValue: settings.preAlertMinutes,
                      decoration: const InputDecoration(
                        labelText: 'Pre-alert time',
                        prefixIcon: Icon(Icons.timer_rounded),
                      ),
                      items: [5, 10, 15]
                          .map((m) => DropdownMenuItem(
                              value: m, child: Text('$m minutes before')))
                          .toList(),
                      onChanged: (v) {
                        if (v != null) settings.setPreAlertMinutes(v);
                      },
                    ),
                  ),
                ],
              ],
            ),
          ),
          const SizedBox(height: AstryxSpacing.sm),
          const AstryxBanner(
            tone: AstryxTone.warning,
            icon: Icons.do_not_disturb_on_rounded,
            title: 'Silent / Do Not Disturb Tip',
            description:
                'To receive sound during silent mode, allow Flowra under Do Not Disturb exceptions or allow Alarms & reminders in Settings → Apps → Flowra → Notifications.',
            isCollapsible: true,
          ),

          // ─── Study Lock ─────────────────────────────────────────
          const _SectionTitle('Distraction Blocker'),
          AstryxCard(
            padding: EdgeInsets.zero,
            elevation: AstryxElevation.low,
            child: AstryxItem(
              icon: Icons.lock_clock_rounded,
              iconColor: ax.tone(AstryxTone.purple).icon,
              title: 'Study Lock',
              subtitle: 'Configure blocked apps & full-screen focus shield',
              onTap: () => Navigator.push(
                context,
                MaterialPageRoute(builder: (_) => const StudyLockScreen()),
              ),
            ),
          ),

          // ─── Profile ────────────────────────────────────────────
          const _SectionTitle('Profile'),
          AstryxCard(
            padding: EdgeInsets.zero,
            elevation: AstryxElevation.low,
            child: Column(
              children: [
                AstryxItem(
                  icon: Icons.person_rounded,
                  title: 'Name',
                  subtitle: settings.userName.isNotEmpty
                      ? settings.userName
                      : 'Not set — tap to add',
                  onTap: () => _showNameDialog(context, settings),
                ),
                const AstryxDivider(indent: 62),
                AstryxItem(
                  icon: Icons.badge_rounded,
                  title: 'Role',
                  subtitle: settings.userRole,
                  onTap: () => _showRoleDialog(context, settings),
                ),
              ],
            ),
          ),

          // ─── Appearance ─────────────────────────────────────────
          const _SectionTitle('Appearance'),
          AstryxCard(
            padding: EdgeInsets.zero,
            elevation: AstryxElevation.low,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                AstryxItem(
                  icon: isDark
                      ? Icons.dark_mode_rounded
                      : Icons.light_mode_rounded,
                  title: 'Theme',
                  subtitle: switch (settings.themeMode) {
                    ThemeMode.light => 'Light mode',
                    ThemeMode.dark => 'Dark mode',
                    _ => 'System default',
                  },
                  onTap: () => _showThemeDialog(context, settings),
                ),
                const AstryxDivider(indent: 62),
                Padding(
                  padding: const EdgeInsets.fromLTRB(
                    AstryxSpacing.md + 2,
                    AstryxSpacing.md,
                    AstryxSpacing.md + 2,
                    AstryxSpacing.md + 2,
                  ),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Row(
                        children: [
                          Text(
                            'Astryx Design Palette',
                            style: TextStyle(
                              fontSize: 13.5,
                              fontWeight: FontWeight.w600,
                              color: ax.textPrimary,
                            ),
                          ),
                          const Spacer(),
                          AstryxBadge(
                            label: settings.astryxPreset.displayName,
                            tone: AstryxTone.accent,
                            isCompact: true,
                          ),
                        ],
                      ),
                      const SizedBox(height: AstryxSpacing.sm),
                      SingleChildScrollView(
                        scrollDirection: Axis.horizontal,
                        physics: const BouncingScrollPhysics(),
                        child: Row(
                          children: AstryxThemePreset.values.map((preset) {
                            final selected = settings.astryxPreset == preset;
                            final previewData = AstryxThemeData.forPresetStatic(
                              preset,
                              ax.brightness,
                            );
                            return Padding(
                              padding: const EdgeInsets.only(right: 8),
                              child: GestureDetector(
                                onTap: () => settings.setAstryxPreset(preset),
                                child: AnimatedContainer(
                                  duration: AstryxMotion.fast,
                                  curve: AstryxMotion.standard,
                                  padding: const EdgeInsets.symmetric(
                                    horizontal: 11,
                                    vertical: 8,
                                  ),
                                  decoration: BoxDecoration(
                                    color: selected
                                        ? previewData.accentMuted
                                        : ax.bgMuted,
                                    borderRadius: BorderRadius.circular(
                                        AstryxRadius.element),
                                    border: Border.all(
                                      color: selected
                                          ? previewData.accent
                                          : ax.border,
                                      width: selected ? 1.5 : 1.0,
                                    ),
                                  ),
                                  child: Row(
                                    mainAxisSize: MainAxisSize.min,
                                    children: [
                                      Container(
                                        width: 14,
                                        height: 14,
                                        decoration: BoxDecoration(
                                          color: previewData.accent,
                                          shape: BoxShape.circle,
                                          border: Border.all(
                                            color: previewData.bgCard,
                                            width: 1.5,
                                          ),
                                        ),
                                      ),
                                      const SizedBox(width: 6),
                                      Text(
                                        preset.displayName
                                            .replaceFirst('Astryx ', '')
                                            .replaceFirst('Flowra ', ''),
                                        style: TextStyle(
                                          fontSize: 12.5,
                                          fontWeight: selected
                                              ? FontWeight.w700
                                              : FontWeight.w500,
                                          color: ax.textPrimary,
                                        ),
                                      ),
                                    ],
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
              ],
            ),
          ),

          // ─── Budget & Currency ──────────────────────────────────
          const _SectionTitle('Budget & Currency'),
          AstryxCard(
            padding: EdgeInsets.zero,
            elevation: AstryxElevation.low,
            child: Column(
              children: [
                AstryxItem(
                  icon: Icons.currency_exchange_rounded,
                  title: 'Currency',
                  subtitle:
                      '${settings.currencySymbol} (${settings.currencyCode})',
                  onTap: () => _showCurrencyDialog(context, settings),
                ),
                const AstryxDivider(indent: 62),
                AstryxItem(
                  icon: Icons.savings_rounded,
                  iconColor: ax.tone(AstryxTone.success).solid,
                  title: 'Monthly Budget',
                  subtitle: settings.monthlyBudget > 0
                      ? CurrencyHelper.format(
                          settings.monthlyBudget, settings.currencySymbol)
                      : 'Not set',
                  onTap: () => _showBudgetDialog(context, settings),
                ),
              ],
            ),
          ),

          // ─── Data Management ────────────────────────────────────
          const _SectionTitle('Data'),
          AstryxCard(
            padding: EdgeInsets.zero,
            elevation: AstryxElevation.low,
            child: Column(
              children: [
                AstryxItem(
                  icon: Icons.download_rounded,
                  title: 'Export Expenses as CSV',
                  subtitle: 'Save to phone storage',
                  onTap: () => _exportData(context),
                ),
                const AstryxDivider(indent: 62),
                AstryxItem(
                  icon: Icons.delete_forever_rounded,
                  iconColor: errorColor,
                  title: 'Clear All Data',
                  subtitle: 'Delete all tasks, expenses, and budgets',
                  titleColor: errorColor,
                  onTap: () => _clearData(context),
                ),
              ],
            ),
          ),

          // ─── About ─────────────────────────────────────────────
          const _SectionTitle('About'),
          AstryxCard(
            padding: EdgeInsets.zero,
            elevation: AstryxElevation.low,
            child: Column(
              children: [
                AstryxItem(
                  icon: Icons.favorite_rounded,
                  iconColor: ax.tone(AstryxTone.pink).solid,
                  title: 'About the Developer',
                  subtitle: 'Connect & support',
                  onTap: () => Navigator.push(
                    context,
                    MaterialPageRoute(builder: (_) => const DonationScreen()),
                  ),
                ),
                const AstryxDivider(indent: 62),
                FutureBuilder<String>(
                  future: AppVersionService.getFullVersionString(),
                  initialData: AppVersionService.currentVersionString,
                  builder: (context, snapshot) {
                    final versionStr =
                        snapshot.data ?? AppVersionService.currentVersionString;
                    return AstryxItem(
                      icon: Icons.info_rounded,
                      title: 'About Flowra',
                      subtitle: versionStr,
                      onTap: () => _showAboutDialog(context, versionStr),
                    );
                  },
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  void _showNameDialog(BuildContext context, SettingsProvider settings) {
    final controller = TextEditingController(text: settings.userName);
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Your Name'),
        content: TextField(
          controller: controller,
          autofocus: true,
          textCapitalization: TextCapitalization.words,
          decoration: const InputDecoration(
            hintText: 'Enter your name',
            prefixIcon: Icon(Icons.person_rounded),
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Cancel'),
          ),
          AstryxButton(
            label: 'Save',
            size: AstryxButtonSize.sm,
            onPressed: () {
              settings.setUserName(controller.text.trim());
              Navigator.pop(ctx);
            },
          ),
        ],
      ),
    );
  }

  void _showRoleDialog(BuildContext context, SettingsProvider settings) {
    final ax = AstryxThemeData.of(context);
    showDialog(
      context: context,
      builder: (ctx) => SimpleDialog(
        title: const Text('Select Your Role'),
        children: AppConstants.userRoles
            .map(
              (role) => ListTile(
                title: Text(role),
                trailing: settings.userRole == role
                    ? Icon(Icons.check_rounded, color: ax.accent)
                    : null,
                onTap: () {
                  settings.setUserRole(role);
                  Navigator.pop(ctx);
                },
              ),
            )
            .toList(),
      ),
    );
  }

  void _showThemeDialog(BuildContext context, SettingsProvider settings) {
    showDialog(
      context: context,
      builder: (ctx) => SimpleDialog(
        title: const Text('Choose Theme'),
        children: [
          _themeOption(ctx, settings, ThemeMode.system, 'System Default',
              Icons.brightness_auto_rounded),
          _themeOption(ctx, settings, ThemeMode.light, 'Light Mode',
              Icons.light_mode_rounded),
          _themeOption(ctx, settings, ThemeMode.dark, 'Dark Mode',
              Icons.dark_mode_rounded),
        ],
      ),
    );
  }

  Widget _themeOption(BuildContext ctx, SettingsProvider settings,
      ThemeMode mode, String label, IconData icon) {
    final ax = AstryxThemeData.of(ctx);
    return ListTile(
      leading: Icon(icon),
      title: Text(label),
      trailing: settings.themeMode == mode
          ? Icon(Icons.check_rounded, color: ax.accent)
          : null,
      onTap: () {
        settings.setThemeMode(mode);
        Navigator.pop(ctx);
      },
    );
  }

  void _showCurrencyDialog(BuildContext context, SettingsProvider settings) {
    final ax = AstryxThemeData.of(context);
    showDialog(
      context: context,
      builder: (ctx) => SimpleDialog(
        title: const Text('Select Currency'),
        children: AppConstants.currencies.entries
            .map(
              (e) => ListTile(
                title: Text('${e.value} ${e.key}'),
                trailing: settings.currencyCode == e.key
                    ? Icon(Icons.check_rounded, color: ax.accent)
                    : null,
                onTap: () {
                  settings.setCurrency(e.key, e.value);
                  Navigator.pop(ctx);
                },
              ),
            )
            .toList(),
      ),
    );
  }

  void _showBudgetDialog(BuildContext context, SettingsProvider settings) {
    final controller = TextEditingController(
      text: settings.monthlyBudget > 0
          ? settings.monthlyBudget.toStringAsFixed(0)
          : '',
    );

    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Set Monthly Budget'),
        content: TextField(
          controller: controller,
          keyboardType: TextInputType.number,
          decoration: InputDecoration(
            hintText: 'Enter amount',
            prefixText: '${settings.currencySymbol} ',
          ),
        ),
        actions: [
          TextButton(
            onPressed: () {
              settings.setMonthlyBudget(0);
              Navigator.pop(ctx);
            },
            child: const Text('Clear'),
          ),
          AstryxButton(
            label: 'Save',
            size: AstryxButtonSize.sm,
            onPressed: () {
              final amount = double.tryParse(controller.text.trim());
              if (amount != null && amount > 0) {
                settings.setMonthlyBudget(amount);
              }
              Navigator.pop(ctx);
            },
          ),
        ],
      ),
    );
  }

  Future<void> _exportData(BuildContext context) async {
    final expenseProvider = context.read<ExpenseProvider>();
    try {
      final expenses = await expenseProvider.getAllExpenses();
      if (expenses.isEmpty) {
        if (context.mounted) {
          ScaffoldMessenger.of(context).showSnackBar(
            const SnackBar(content: Text('No expenses to export')),
          );
        }
        return;
      }

      final month = DateTimeHelper.formatMonth(DateTime.now());
      final path = await ExportService.exportExpensesToCsv(expenses, month);

      if (context.mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(
            content: Text('Exported to: $path'),
            duration: const Duration(seconds: 4),
          ),
        );
      }
    } catch (e) {
      if (context.mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Export failed: $e')),
        );
      }
    }
  }

  Future<void> _clearData(BuildContext context) async {
    final taskProvider = context.read<TaskProvider>();
    final expenseProvider = context.read<ExpenseProvider>();

    final confirmed = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Clear All Data'),
        content: const Text(
          'This will permanently delete all tasks, expenses, budgets, and settings.\n\nThis action cannot be undone.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx, false),
            child: const Text('Cancel'),
          ),
          AstryxButton(
            label: 'Delete Everything',
            variant: AstryxButtonVariant.destructive,
            size: AstryxButtonSize.sm,
            onPressed: () => Navigator.pop(ctx, true),
          ),
        ],
      ),
    );

    if (confirmed == true && context.mounted) {
      await DatabaseService().clearAllData();
      await taskProvider.loadTodayTasks();
      await expenseProvider.loadAll();
      if (context.mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          const SnackBar(content: Text('All data cleared')),
        );
      }
    }
  }

  void _showAboutDialog(BuildContext context, [String? versionText]) {
    final ax = AstryxThemeData.of(context);
    final displayVersion =
        versionText ?? AppVersionService.currentVersionString;
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: Row(
          children: [
            Container(
              width: 42,
              height: 42,
              decoration: BoxDecoration(
                borderRadius: BorderRadius.circular(AstryxRadius.element),
                color: ax.accentMuted,
                border: Border.all(color: ax.border, width: 1.0),
              ),
              child: ClipRRect(
                borderRadius: BorderRadius.circular(AstryxRadius.element),
                child: Image.asset(
                  AppConstants.vexoraLogoPath,
                  fit: BoxFit.cover,
                  errorBuilder: (_, __, ___) => Icon(
                    Icons.access_time_filled_rounded,
                    color: ax.accent,
                  ),
                ),
              ),
            ),
            const SizedBox(width: 12),
            Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Flowra',
                  style: TextStyle(
                    fontWeight: FontWeight.w800,
                    color: ax.textPrimary,
                  ),
                ),
                Text(
                  'By Vexora Technology',
                  style: TextStyle(
                    fontSize: 11.5,
                    color: ax.accent,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ],
            ),
          ],
        ),
        content: Column(
          mainAxisSize: MainAxisSize.min,
          crossAxisAlignment: CrossAxisAlignment.start,
          children: [
            AstryxBadge(
              label: displayVersion,
              tone: AstryxTone.accent,
              isCompact: true,
            ),
            const SizedBox(height: 10),
            Text(
              AppConstants.appDescription,
              style: TextStyle(color: ax.textSecondary, height: 1.4),
            ),
            const SizedBox(height: 10),
            AstryxCard(
              variant: AstryxCardVariant.tinted,
              tone: AstryxTone.accent,
              padding: const EdgeInsets.all(10),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Crafted by Vexora Technology for students',
                    style: TextStyle(
                      fontSize: 12,
                      fontWeight: FontWeight.w700,
                      color: ax.accent,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    'Lead Developer: Jay',
                    style: TextStyle(
                      fontSize: 11.5,
                      fontWeight: FontWeight.w600,
                      color: ax.textPrimary,
                    ),
                  ),
                ],
              ),
            ),
            const SizedBox(height: 10),
            Text(
              '• 100% offline\n• No ads, no tracking\n• No account required\n• Your data stays on your phone',
              style: TextStyle(fontSize: 13, color: ax.textSecondary),
            ),
            const SizedBox(height: 8),
            Text(
              AppConstants.copyrightClaim,
              style: TextStyle(fontSize: 11, color: ax.textSecondary),
            ),
          ],
        ),
        actions: [
          TextButton(
            onPressed: () => launchUrl(
              Uri.parse(AppConstants.githubProfileUrl),
              mode: LaunchMode.externalApplication,
            ),
            child: const Text('GitHub'),
          ),
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Close'),
          ),
        ],
      ),
    );
  }
}

class _SectionTitle extends StatelessWidget {
  final String title;
  const _SectionTitle(this.title);

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    return Padding(
      padding: const EdgeInsets.fromLTRB(4, 20, 4, 8),
      child: Text(
        title,
        style: TextStyle(
          fontSize: 12.5,
          fontWeight: FontWeight.w700,
          color: ax.accent,
          letterSpacing: 0.4,
        ),
      ),
    );
  }
}
