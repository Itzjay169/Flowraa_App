/// Study Lock — Distraction Blocker screen styled with Astryx components.
/// Manages master toggle, active lock status, restricted settings guidance,
/// permission cards, blocked apps list with search, and session history.
library;

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:intl/intl.dart';
import 'package:flowra/design_system/astryx.dart';
import 'package:flowra/providers/study_lock_provider.dart';
import 'package:flowra/widgets/common_widgets.dart';

class StudyLockScreen extends StatefulWidget {
  const StudyLockScreen({super.key});

  @override
  State<StudyLockScreen> createState() => _StudyLockScreenState();
}

class _StudyLockScreenState extends State<StudyLockScreen>
    with SingleTickerProviderStateMixin, WidgetsBindingObserver {
  late TabController _tabController;
  int _activeTab = 0;
  final TextEditingController _searchController = TextEditingController();
  String _searchQuery = '';

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _tabController = TabController(length: 3, vsync: this);
    _tabController.addListener(() {
      if (!_tabController.indexIsChanging && _activeTab != _tabController.index) {
        setState(() => _activeTab = _tabController.index);
      }
    });
    WidgetsBinding.instance.addPostFrameCallback((_) {
      final p = context.read<StudyLockProvider>();
      p.checkPermissions();
      p.loadBlockedApps();
      p.loadSessionHistory();
    });
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    _tabController.dispose();
    _searchController.dispose();
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      final p = context.read<StudyLockProvider>();
      p.checkPermissions();
      p.syncNativeStatus();
    }
  }

  @override
  Widget build(BuildContext context) {
    final lock = context.watch<StudyLockProvider>();
    final ax = AstryxThemeData.of(context);

    return Scaffold(
      appBar: AppBar(
        title: const Row(
          children: [
            Icon(Icons.lock_clock_rounded, size: 22),
            SizedBox(width: 8),
            Text('Study Lock'),
          ],
        ),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh_rounded),
            tooltip: 'Refresh Status',
            onPressed: () {
              lock.checkPermissions();
              lock.syncNativeStatus();
              lock.loadBlockedApps();
              lock.loadSessionHistory();
            },
          ),
        ],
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
              value: _activeTab,
              onChanged: (idx) {
                setState(() => _activeTab = idx);
                _tabController.animateTo(idx);
              },
              segments: const [
                AstryxSegment(
                  value: 0,
                  label: 'Status',
                  icon: Icons.dashboard_rounded,
                ),
                AstryxSegment(
                  value: 1,
                  label: 'Blocked',
                  icon: Icons.block_rounded,
                ),
                AstryxSegment(
                  value: 2,
                  label: 'History',
                  icon: Icons.history_rounded,
                ),
              ],
            ),
          ),
        ),
      ),
      body: TabBarView(
        controller: _tabController,
        children: [
          _buildStatusTab(context, lock, ax),
          _buildBlockedAppsTab(context, lock, ax),
          _buildHistoryTab(context, lock, ax),
        ],
      ),
      floatingActionButton: !lock.isLockActive && lock.masterEnabled
          ? FloatingActionButton.extended(
              onPressed: () => _showStartLockDialog(context, lock),
              icon: const Icon(Icons.play_arrow_rounded),
              label: const Text('Start Study Lock'),
            )
          : null,
    );
  }

  // ─── Status & Active Session Tab ──────────────────────────────────────

  Widget _buildStatusTab(
    BuildContext context,
    StudyLockProvider lock,
    AstryxThemeData ax,
  ) {
    return ListView(
      padding: const EdgeInsets.fromLTRB(
        AstryxSpacing.base,
        AstryxSpacing.sm,
        AstryxSpacing.base,
        100,
      ),
      children: [
        _buildMasterToggleCard(context, lock, ax),
        const SizedBox(height: AstryxSpacing.md),

        _buildEnforcementModeBanner(lock),
        const SizedBox(height: AstryxSpacing.md),

        if (lock.isLockActive) ...[
          _buildActiveLockCard(context, lock, ax),
          const SizedBox(height: AstryxSpacing.md),
        ],

        if (!lock.isFullBlockerReady) ...[
          _buildRestrictedSettingsGuidance(context, lock, ax),
          const SizedBox(height: AstryxSpacing.md),
        ],

        _buildPrivacyBanner(),
        const SizedBox(height: AstryxSpacing.md),

        _buildPermissionsSection(context, lock, ax),
      ],
    );
  }

  Widget _buildEnforcementModeBanner(StudyLockProvider lock) {
    final isFull = lock.isFullBlockerReady;

    return AstryxBanner(
      tone: isFull ? AstryxTone.success : AstryxTone.accent,
      icon: isFull ? Icons.verified_user_rounded : Icons.timer_outlined,
      title: isFull
          ? 'Full Distraction Blocker Mode'
          : 'Self-Discipline / Focus Timer Mode',
      description: isFull
          ? 'Active & Guarding: Distracting apps on your blocked list will be prevented from opening.'
          : 'Focus timer, statistics, and reminders work offline. Sideloaded APK protections restrict automatic app blocking until granted below.',
    );
  }

  Widget _buildRestrictedSettingsGuidance(
    BuildContext context,
    StudyLockProvider lock,
    AstryxThemeData ax,
  ) {
    final warningColors = ax.tone(AstryxTone.warning);

    return AstryxBanner(
      tone: AstryxTone.warning,
      icon: Icons.security_update_warning_rounded,
      title: 'Seeing "App was denied access"?',
      description:
          'Android 13+ locks Usage Access & Accessibility on sideloaded APKs by default. Tap below for safe setup steps, or keep using Self-Discipline Mode.',
      isCollapsible: true,
      initiallyExpanded: true,
      body: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Text(
            'How to allow access on Android 13+:',
            style: TextStyle(
              fontSize: 12.5,
              fontWeight: FontWeight.w700,
              color: ax.textPrimary,
            ),
          ),
          const SizedBox(height: AstryxSpacing.sm),
          const _StepGuideRow(
            step: '1',
            text: 'Tap the "Open Flowra App Info" button below.',
          ),
          const _StepGuideRow(
            step: '2',
            text: 'In the top-right corner, tap the 3 dots (⋮) menu.',
          ),
          const _StepGuideRow(
            step: '3',
            text:
                'Select "Allow restricted settings" and authenticate with your PIN/fingerprint.',
          ),
          const _StepGuideRow(
            step: '4',
            text:
                'Return here and toggle "Usage Access" or "Accessibility" on.',
          ),
          const SizedBox(height: AstryxSpacing.sm + 2),
          AstryxCard(
            variant: AstryxCardVariant.muted,
            padding: const EdgeInsets.all(10),
            child: Row(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Icon(Icons.info_outline_rounded,
                    size: 16, color: warningColors.icon),
                const SizedBox(width: 8),
                Expanded(
                  child: Text(
                    'Manufacturer Note: Grant access only if you trust Flowra. If your phone manufacturer hides the 3 dots, you can continue using Flowra in Self-Discipline Mode without blocking.',
                    style: TextStyle(
                      fontSize: 11.5,
                      color: ax.textSecondary,
                      height: 1.35,
                    ),
                  ),
                ),
              ],
            ),
          ),
          const SizedBox(height: AstryxSpacing.md),
          AstryxButton(
            label: 'Open Flowra App Info',
            icon: Icons.settings_applications_rounded,
            isFullWidth: true,
            customColor: warningColors.solid,
            onPressed: () => lock.openAppInfoSettings(),
          ),
        ],
      ),
    );
  }

  Widget _buildMasterToggleCard(
    BuildContext context,
    StudyLockProvider lock,
    AstryxThemeData ax,
  ) {
    final tc = ax.tone(lock.masterEnabled ? AstryxTone.accent : AstryxTone.neutral);

    return AstryxCard(
      variant: lock.masterEnabled
          ? AstryxCardVariant.tinted
          : AstryxCardVariant.defaultCard,
      tone: AstryxTone.accent,
      elevation: AstryxElevation.low,
      padding: const EdgeInsets.symmetric(
        horizontal: AstryxSpacing.base,
        vertical: AstryxSpacing.md,
      ),
      child: Row(
        children: [
          Container(
            width: 44,
            height: 44,
            decoration: BoxDecoration(
              color: lock.masterEnabled ? ax.accent : ax.neutralFill,
              borderRadius: BorderRadius.circular(AstryxRadius.element),
            ),
            child: Icon(
              lock.masterEnabled
                  ? Icons.shield_rounded
                  : Icons.shield_outlined,
              color: lock.masterEnabled ? ax.onAccent : ax.iconSecondary,
              size: 24,
            ),
          ),
          const SizedBox(width: AstryxSpacing.md + 2),
          Expanded(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'Study Lock Shield',
                  style: TextStyle(
                    fontSize: 15.5,
                    fontWeight: FontWeight.w700,
                    color: ax.textPrimary,
                  ),
                ),
                const SizedBox(height: 2),
                Text(
                  lock.masterEnabled
                      ? 'Active — Distraction blocker ready'
                      : 'Disabled — Tasks will not block apps',
                  style: TextStyle(
                    fontSize: 12,
                    color: lock.masterEnabled ? tc.text : ax.textSecondary,
                  ),
                ),
              ],
            ),
          ),
          Switch.adaptive(
            value: lock.masterEnabled,
            onChanged: (val) => lock.setMasterEnabled(val),
          ),
        ],
      ),
    );
  }

  Widget _buildActiveLockCard(
    BuildContext context,
    StudyLockProvider lock,
    AstryxThemeData ax,
  ) {
    final minutes = lock.remainingSeconds ~/ 60;
    final seconds = lock.remainingSeconds % 60;
    final timeStr =
        '${minutes.toString().padLeft(2, '0')}:${seconds.toString().padLeft(2, '0')}';
    final progress = lock.durationMinutes > 0
        ? (1.0 - (lock.remainingSeconds / (lock.durationMinutes * 60)))
            .clamp(0.0, 1.0)
        : 0.0;

    return AstryxCard(
      variant: AstryxCardVariant.tinted,
      tone: AstryxTone.purple,
      elevation: AstryxElevation.high,
      padding: const EdgeInsets.all(AstryxSpacing.xl),
      child: Column(
        children: [
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              AstryxBadge(
                label: lock.isFullBlockerReady
                    ? 'BLOCKING ACTIVE'
                    : 'SELF-DISCIPLINE',
                tone: lock.isFullBlockerReady
                    ? AstryxTone.success
                    : AstryxTone.warning,
                showStatusDot: true,
                isPulsing: true,
                isCompact: true,
              ),
              AstryxBadge(
                label: '${lock.durationMinutes}m Session',
                tone: AstryxTone.neutral,
                isCompact: true,
              ),
            ],
          ),
          const SizedBox(height: AstryxSpacing.base),
          Text(
            lock.currentTaskTitle,
            textAlign: TextAlign.center,
            style: TextStyle(
              fontSize: 19,
              fontWeight: FontWeight.w700,
              color: ax.textPrimary,
            ),
          ),
          const SizedBox(height: AstryxSpacing.xl),
          Stack(
            alignment: Alignment.center,
            children: [
              SizedBox(
                width: 156,
                height: 156,
                child: CircularProgressIndicator(
                  value: progress,
                  strokeWidth: 9,
                  backgroundColor: ax.track,
                  valueColor: AlwaysStoppedAnimation(ax.accent),
                ),
              ),
              Column(
                mainAxisSize: MainAxisSize.min,
                children: [
                  Text(
                    timeStr,
                    style: TextStyle(
                      fontSize: 34,
                      fontWeight: FontWeight.w800,
                      color: ax.textPrimary,
                      letterSpacing: -0.5,
                    ),
                  ),
                  const SizedBox(height: 2),
                  Text(
                    'REMAINING',
                    style: TextStyle(
                      fontSize: 10.5,
                      fontWeight: FontWeight.w700,
                      letterSpacing: 1.2,
                      color: ax.textSecondary,
                    ),
                  ),
                ],
              ),
            ],
          ),
          const SizedBox(height: AstryxSpacing.lg),
          AstryxBadge(
            label: lock.isFullBlockerReady
                ? 'Blocked App Attempts: ${lock.blockedAttemptsCount}'
                : 'Self-Discipline Mode: Focus timer active',
            tone: AstryxTone.warning,
            icon: Icons.shield_outlined,
          ),
          const SizedBox(height: AstryxSpacing.lg),
          AstryxButton(
            label: 'End Study Session Early',
            icon: Icons.stop_circle_outlined,
            variant: AstryxButtonVariant.destructive,
            isFullWidth: true,
            onPressed: () => _confirmEndSessionEarly(context, lock),
          ),
        ],
      ),
    );
  }

  Widget _buildPrivacyBanner() {
    return const AstryxBanner(
      tone: AstryxTone.teal,
      icon: Icons.privacy_tip_rounded,
      title: '100% Offline & Private',
      description:
          'Study Lock works completely on your device. It never reads your messages, browsing history, passwords, or personal app data.',
    );
  }

  Widget _buildPermissionsSection(
    BuildContext context,
    StudyLockProvider lock,
    AstryxThemeData ax,
  ) {
    final perms = lock.permissions;

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(
          'Permission Health Status',
          style: TextStyle(
            fontSize: 16,
            fontWeight: FontWeight.w700,
            color: ax.textPrimary,
          ),
        ),
        const SizedBox(height: 3),
        Text(
          'Ensure permissions are granted for reliable distraction blocking:',
          style: TextStyle(fontSize: 12.5, color: ax.textSecondary),
        ),
        const SizedBox(height: AstryxSpacing.md),

        AstryxCard(
          padding: EdgeInsets.zero,
          elevation: AstryxElevation.low,
          child: Column(
            children: [
              _PermissionRow(
                title: 'Notifications',
                subtitle:
                    'Alerts you when scheduled sessions begin & displays countdown',
                isGranted: perms['notification'] == true,
                onTap: () => lock.requestPermission('notification'),
                icon: Icons.notifications_active_rounded,
              ),
              const AstryxDivider(indent: 62),
              _PermissionRow(
                title: 'Exact Alarms',
                subtitle:
                    'Required on Android 12+ to trigger prompts at exact minutes',
                isGranted: perms['exactAlarm'] == true,
                onTap: () => lock.requestPermission('exactAlarm'),
                icon: Icons.alarm_rounded,
              ),
              const AstryxDivider(indent: 62),
              _PermissionRow(
                title: 'Usage Access (Primary Detector)',
                subtitle:
                    'Detects blocked apps. Android 13+ sideloaded APKs require App Info > Allow restricted settings.',
                isGranted: perms['usageAccess'] == true,
                onTap: () => lock.requestPermission('usageAccess'),
                icon: Icons.data_usage_rounded,
              ),
              const AstryxDivider(indent: 62),
              _PermissionRow(
                title: 'Accessibility Service (Fast Redirect)',
                subtitle:
                    'Optional instant detector. Android 13+ sideloads require Allow restricted settings.',
                isGranted: perms['accessibility'] == true,
                onTap: () => lock.requestPermission('accessibility'),
                icon: Icons.accessibility_new_rounded,
              ),
              const AstryxDivider(indent: 62),
              _PermissionRow(
                title: 'Display Over Other Apps',
                subtitle:
                    'Presents the full-screen focus shield over blocked apps',
                isGranted: perms['overlay'] == true,
                onTap: () => lock.requestPermission('overlay'),
                icon: Icons.layers_rounded,
              ),
              const AstryxDivider(indent: 62),
              _PermissionRow(
                title: 'Battery Optimization Exemption',
                subtitle:
                    'Prevents battery saver from stopping offline session monitoring',
                isGranted: perms['batteryOptimization'] == true,
                onTap: () => lock.requestPermission('batteryOptimization'),
                icon: Icons.battery_charging_full_rounded,
              ),
            ],
          ),
        ),
      ],
    );
  }

  // ─── Blocked Apps Tab ─────────────────────────────────────────────────

  Widget _buildBlockedAppsTab(
    BuildContext context,
    StudyLockProvider lock,
    AstryxThemeData ax,
  ) {
    final filtered = lock.blockedApps.where((app) {
      if (_searchQuery.isEmpty) return true;
      return app.appName.toLowerCase().contains(_searchQuery.toLowerCase()) ||
          app.packageName.toLowerCase().contains(_searchQuery.toLowerCase());
    }).toList();

    return Column(
      children: [
        Padding(
          padding: const EdgeInsets.all(AstryxSpacing.base),
          child: Row(
            children: [
              Expanded(
                child: TextField(
                  controller: _searchController,
                  decoration: InputDecoration(
                    hintText: 'Search blocked apps...',
                    prefixIcon: const Icon(Icons.search_rounded),
                    suffixIcon: _searchQuery.isNotEmpty
                        ? IconButton(
                            icon: const Icon(Icons.clear_rounded),
                            onPressed: () {
                              _searchController.clear();
                              setState(() => _searchQuery = '');
                            },
                          )
                        : null,
                    isDense: true,
                    contentPadding: const EdgeInsets.symmetric(
                        horizontal: 14, vertical: 11),
                  ),
                  onChanged: (val) => setState(() => _searchQuery = val),
                ),
              ),
              const SizedBox(width: AstryxSpacing.sm),
              AstryxButton(
                label: 'Add App',
                icon: Icons.add_rounded,
                size: AstryxButtonSize.md,
                onPressed: () => _showAddAppModal(context, lock),
              ),
            ],
          ),
        ),
        Padding(
          padding: const EdgeInsets.symmetric(horizontal: AstryxSpacing.base),
          child: Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: [
              AstryxBadge(
                label:
                    '${lock.activeBlockedApps.length} of ${lock.blockedApps.length} blocked',
                tone: AstryxTone.accent,
                isCompact: true,
              ),
              Text(
                'Auto-blocking during sessions',
                style: TextStyle(fontSize: 11.5, color: ax.textSecondary),
              ),
            ],
          ),
        ),
        const SizedBox(height: AstryxSpacing.sm),
        Expanded(
          child: filtered.isEmpty
              ? EmptyState(
                  title: _searchQuery.isEmpty
                      ? 'No blocked apps configured'
                      : 'No matching apps',
                  subtitle: _searchQuery.isEmpty
                      ? 'Tap Add App to shield distracting applications'
                      : 'No apps match "$_searchQuery"',
                  icon: Icons.apps_rounded,
                )
              : ListView.separated(
                  padding: const EdgeInsets.fromLTRB(
                    AstryxSpacing.base,
                    AstryxSpacing.xs,
                    AstryxSpacing.base,
                    100,
                  ),
                  itemCount: filtered.length,
                  separatorBuilder: (_, __) =>
                      const SizedBox(height: AstryxSpacing.sm),
                  itemBuilder: (ctx, idx) {
                    final app = filtered[idx];
                    return AstryxCard(
                      padding: const EdgeInsets.symmetric(
                        horizontal: AstryxSpacing.md,
                        vertical: AstryxSpacing.sm,
                      ),
                      customBorderColor: app.isBlocked
                          ? ax.accent.withValues(alpha: 0.30)
                          : null,
                      child: Row(
                        children: [
                          Container(
                            width: 38,
                            height: 38,
                            decoration: BoxDecoration(
                              color: app.isBlocked
                                  ? ax.accentMuted
                                  : ax.neutralFill,
                              borderRadius:
                                  BorderRadius.circular(AstryxRadius.element),
                            ),
                            child: Icon(
                              Icons.android_rounded,
                              size: 20,
                              color: app.isBlocked
                                  ? ax.accent
                                  : ax.iconSecondary,
                            ),
                          ),
                          const SizedBox(width: AstryxSpacing.md),
                          Expanded(
                            child: Column(
                              crossAxisAlignment: CrossAxisAlignment.start,
                              children: [
                                Text(
                                  app.appName,
                                  style: TextStyle(
                                    fontWeight: FontWeight.w600,
                                    fontSize: 14.5,
                                    color: app.isBlocked
                                        ? ax.textPrimary
                                        : ax.textSecondary,
                                  ),
                                ),
                                Text(
                                  app.packageName,
                                  maxLines: 1,
                                  overflow: TextOverflow.ellipsis,
                                  style: TextStyle(
                                    fontSize: 11,
                                    color: ax.textSecondary,
                                  ),
                                ),
                              ],
                            ),
                          ),
                          Switch.adaptive(
                            value: app.isBlocked,
                            onChanged: (val) {
                              if (app.id != null) {
                                lock.toggleAppBlocked(app.id!, val);
                              }
                            },
                          ),
                          IconButton(
                            icon: const Icon(Icons.delete_outline_rounded,
                                size: 19),
                            color: ax.tone(AstryxTone.error).solid,
                            visualDensity: VisualDensity.compact,
                            onPressed: () {
                              if (app.id != null) {
                                lock.removeBlockedApp(app.id!);
                              }
                            },
                          ),
                        ],
                      ),
                    );
                  },
                ),
        ),
      ],
    );
  }

  // ─── History Tab ──────────────────────────────────────────────────────

  Widget _buildHistoryTab(
    BuildContext context,
    StudyLockProvider lock,
    AstryxThemeData ax,
  ) {
    final history = lock.sessionHistory;

    if (history.isEmpty) {
      return const EmptyState(
        title: 'No Study Lock Sessions Yet',
        subtitle: 'Sessions started via schedule or manually will appear here.',
        icon: Icons.history_rounded,
      );
    }

    return ListView.separated(
      padding: const EdgeInsets.fromLTRB(
        AstryxSpacing.base,
        AstryxSpacing.base,
        AstryxSpacing.base,
        100,
      ),
      itemCount: history.length,
      separatorBuilder: (_, __) => const SizedBox(height: AstryxSpacing.sm + 2),
      itemBuilder: (ctx, idx) {
        final s = history[idx];
        final dt = DateTime.tryParse(s.startTime) ?? DateTime.now();
        final dateStr = DateFormat('MMM d, yyyy • h:mm a').format(dt);

        final (statusLabel, tone, statusIcon) = switch (s.status) {
          'completed' => (
              'Completed',
              AstryxTone.success,
              Icons.check_circle_rounded
            ),
          'skipped' => (
              'Skipped',
              AstryxTone.warning,
              Icons.skip_next_rounded
            ),
          'missed' => ('Missed', AstryxTone.error, Icons.cancel_rounded),
          'ended_early' => (
              'Ended Early',
              AstryxTone.orange,
              Icons.stop_circle_rounded
            ),
          _ => ('Active', AstryxTone.accent, Icons.play_arrow_rounded),
        };

        return AstryxCard(
          padding: const EdgeInsets.all(AstryxSpacing.base),
          elevation: AstryxElevation.low,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Expanded(
                    child: Text(
                      s.taskTitle,
                      style: TextStyle(
                        fontSize: 15.5,
                        fontWeight: FontWeight.w700,
                        color: ax.textPrimary,
                      ),
                    ),
                  ),
                  const SizedBox(width: AstryxSpacing.sm),
                  AstryxBadge(
                    label: statusLabel,
                    tone: tone,
                    icon: statusIcon,
                    isCompact: true,
                  ),
                ],
              ),
              const SizedBox(height: 4),
              Text(
                dateStr,
                style: TextStyle(fontSize: 12, color: ax.textSecondary),
              ),
              const SizedBox(height: AstryxSpacing.md),
              Wrap(
                spacing: 8,
                runSpacing: 6,
                children: [
                  AstryxBadge(
                    label: 'Planned: ${s.plannedDurationMinutes}m',
                    tone: AstryxTone.neutral,
                    icon: Icons.timer_outlined,
                    isCompact: true,
                  ),
                  AstryxBadge(
                    label: 'Focused: ${s.actualDurationMinutes}m',
                    tone: AstryxTone.neutral,
                    icon: Icons.hourglass_bottom_rounded,
                    isCompact: true,
                  ),
                  AstryxBadge(
                    label: 'Blocked: ${s.blockedAttemptsCount}',
                    tone: s.blockedAttemptsCount > 0
                        ? AstryxTone.warning
                        : AstryxTone.neutral,
                    icon: Icons.shield_outlined,
                    isCompact: true,
                  ),
                ],
              ),
            ],
          ),
        );
      },
    );
  }

  // ─── Dialogs & Modals ─────────────────────────────────────────────────

  void _showStartLockDialog(BuildContext context, StudyLockProvider lock) {
    final ax = AstryxThemeData.of(context);
    int duration = 25;
    final titleController = TextEditingController(text: 'Deep Focus Session');

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setModalState) => Padding(
          padding: EdgeInsets.only(
            bottom: MediaQuery.of(ctx).viewInsets.bottom + 24,
            left: 20,
            right: 20,
            top: 20,
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              Center(
                child: Container(
                  width: 36,
                  height: 4,
                  decoration: BoxDecoration(
                    color: ax.borderEmphasized,
                    borderRadius: BorderRadius.circular(AstryxRadius.full),
                  ),
                ),
              ),
              const SizedBox(height: 16),
              Row(
                children: [
                  Icon(Icons.lock_clock_rounded, color: ax.accent),
                  const SizedBox(width: 8),
                  Text(
                    'Start Study Lock',
                    style: TextStyle(
                      fontSize: 18,
                      fontWeight: FontWeight.w700,
                      color: ax.textPrimary,
                    ),
                  ),
                ],
              ),
              const SizedBox(height: 16),
              TextField(
                controller: titleController,
                decoration: const InputDecoration(
                  labelText: 'Session Focus Title',
                  prefixIcon: Icon(Icons.edit_rounded),
                ),
              ),
              const SizedBox(height: 16),
              Text(
                'Choose Duration',
                style: TextStyle(
                  fontWeight: FontWeight.w600,
                  fontSize: 13,
                  color: ax.textSecondary,
                ),
              ),
              const SizedBox(height: 8),
              Wrap(
                spacing: 8,
                children: [15, 25, 45, 60, 90].map((d) {
                  final isSelected = duration == d;
                  return ChoiceChip(
                    label: Text('${d}m'),
                    selected: isSelected,
                    selectedColor: ax.accent,
                    labelStyle: TextStyle(
                      color: isSelected ? ax.onAccent : ax.textPrimary,
                      fontWeight: FontWeight.w700,
                    ),
                    onSelected: (sel) {
                      if (sel) setModalState(() => duration = d);
                    },
                  );
                }).toList(),
              ),
              const SizedBox(height: 16),
              if (!lock.isFullBlockerReady) ...[
                const AstryxBanner(
                  tone: AstryxTone.warning,
                  icon: Icons.info_outline_rounded,
                  title: 'Self-Discipline Mode',
                  description:
                      'Distraction blocking requires Usage Access or Accessibility. Your timer and focus sessions will still be tracked.',
                ),
                const SizedBox(height: 16),
              ],
              AstryxButton(
                label: lock.isFullBlockerReady
                    ? 'Start Distraction Blocker'
                    : 'Start Focus Session (Self-Discipline)',
                icon: Icons.play_arrow_rounded,
                isFullWidth: true,
                size: AstryxButtonSize.lg,
                onPressed: () async {
                  Navigator.pop(ctx);
                  await lock.startStudyLock(
                    taskTitle: titleController.text.trim().isEmpty
                        ? 'Study Session'
                        : titleController.text.trim(),
                    durationMinutes: duration,
                  );
                  _tabController.animateTo(0);
                },
              ),
            ],
          ),
        ),
      ),
    );
  }

  void _confirmEndSessionEarly(
      BuildContext context, StudyLockProvider lock) {
    showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('End Study Session Early?'),
        content: const Text(
          'Are you sure you want to stop Study Lock now? Distraction blocking will be deactivated immediately.',
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Keep Focusing'),
          ),
          AstryxButton(
            label: 'End Session',
            variant: AstryxButtonVariant.destructive,
            size: AstryxButtonSize.sm,
            onPressed: () async {
              Navigator.pop(ctx);
              await lock.stopStudyLock(endedEarly: true);
            },
          ),
        ],
      ),
    );
  }

  void _showAddAppModal(BuildContext context, StudyLockProvider lock) {
    final ax = AstryxThemeData.of(context);
    lock.loadInstalledApps();
    String query = '';

    showModalBottomSheet(
      context: context,
      isScrollControlled: true,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setModalState) {
          final installed = lock.installedApps;
          final blockedPkgs =
              lock.blockedApps.map((b) => b.packageName).toSet();

          final available = installed.where((app) {
            final pkg = app['packageName'] as String? ?? '';
            final name = app['appName'] as String? ?? '';
            final matchesQuery = query.isEmpty ||
                name.toLowerCase().contains(query.toLowerCase()) ||
                pkg.toLowerCase().contains(query.toLowerCase());
            return matchesQuery && !blockedPkgs.contains(pkg);
          }).toList();

          return SizedBox(
            height: MediaQuery.of(ctx).size.height * 0.75,
            child: Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    'Select App to Block',
                    style: TextStyle(
                      fontSize: 18,
                      fontWeight: FontWeight.w700,
                      color: ax.textPrimary,
                    ),
                  ),
                  const SizedBox(height: 12),
                  TextField(
                    decoration: const InputDecoration(
                      hintText: 'Search installed apps...',
                      prefixIcon: Icon(Icons.search_rounded),
                      isDense: true,
                    ),
                    onChanged: (val) => setModalState(() => query = val),
                  ),
                  const SizedBox(height: 16),
                  Expanded(
                    child: lock.isLoading
                        ? const Center(child: CircularProgressIndicator())
                        : available.isEmpty
                            ? Center(
                                child: Text(
                                  installed.isEmpty
                                      ? 'No launchable apps found'
                                      : 'No additional apps match query',
                                  style: TextStyle(color: ax.textSecondary),
                                ),
                              )
                            : ListView.separated(
                                itemCount: available.length,
                                separatorBuilder: (_, __) =>
                                    const AstryxDivider(),
                                itemBuilder: (ctx, i) {
                                  final app = available[i];
                                  final pkg =
                                      app['packageName'] as String? ?? '';
                                  final name =
                                      app['appName'] as String? ?? '';

                                  return AstryxItem(
                                    icon: Icons.android_rounded,
                                    title: name,
                                    subtitle: pkg,
                                    trailing: IconButton(
                                      icon: Icon(
                                        Icons.add_circle_outline_rounded,
                                        color: ax.accent,
                                      ),
                                      onPressed: () {
                                        lock.addBlockedApp(pkg, name);
                                        setModalState(() {});
                                      },
                                    ),
                                  );
                                },
                              ),
                  ),
                ],
              ),
            ),
          );
        },
      ),
    );
  }
}

class _PermissionRow extends StatelessWidget {
  final String title;
  final String subtitle;
  final bool isGranted;
  final VoidCallback onTap;
  final IconData icon;

  const _PermissionRow({
    required this.title,
    required this.subtitle,
    required this.isGranted,
    required this.onTap,
    required this.icon,
  });

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final successColor = ax.tone(AstryxTone.success).solid;
    final warningColor = ax.tone(AstryxTone.warning).solid;

    return AstryxItem(
      icon: icon,
      iconColor: isGranted ? successColor : warningColor,
      title: title,
      subtitle: subtitle,
      onTap: isGranted ? null : onTap,
      trailing: isGranted
          ? const AstryxBadge(
              label: 'Allowed',
              tone: AstryxTone.success,
              icon: Icons.check_circle_rounded,
              isCompact: true,
            )
          : AstryxButton(
              label: 'Enable',
              size: AstryxButtonSize.sm,
              variant: AstryxButtonVariant.secondary,
              customColor: warningColor,
              onPressed: onTap,
            ),
    );
  }
}

class _StepGuideRow extends StatelessWidget {
  final String step;
  final String text;

  const _StepGuideRow({required this.step, required this.text});

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final warningColors = ax.tone(AstryxTone.warning);

    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 3),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Container(
            width: 20,
            height: 20,
            alignment: Alignment.center,
            decoration: BoxDecoration(
              color: warningColors.solid,
              shape: BoxShape.circle,
            ),
            child: Text(
              step,
              style: TextStyle(
                fontSize: 10.5,
                fontWeight: FontWeight.w800,
                color: warningColors.onSolid,
              ),
            ),
          ),
          const SizedBox(width: 8),
          Expanded(
            child: Text(
              text,
              style: TextStyle(
                fontSize: 12,
                color: ax.textPrimary,
                height: 1.35,
              ),
            ),
          ),
        ],
      ),
    );
  }
}
