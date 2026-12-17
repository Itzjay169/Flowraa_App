/// Study Focus / Pomodoro Timer screen for distraction-free study sessions.
library;

import 'dart:async';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:provider/provider.dart';
import 'package:flowra/design_system/astryx.dart';
import 'package:flowra/models/task.dart';
import 'package:flowra/providers/task_provider.dart';
import 'package:flowra/utils/theme.dart';
import 'package:flowra/widgets/common_widgets.dart';
import 'package:flowra/widgets/celebration_dialog.dart';

class StudyFocusScreen extends StatefulWidget {
  final Task? initialTask;

  const StudyFocusScreen({super.key, this.initialTask});

  @override
  State<StudyFocusScreen> createState() => _StudyFocusScreenState();
}

class _StudyFocusScreenState extends State<StudyFocusScreen> {
  static const List<int> _presetMinutes = [25, 45, 60, 5, 15];

  late int _selectedMinutes;
  int? _customMinutes;
  late int _remainingSeconds;
  Timer? _timer;
  bool _isRunning = false;
  Task? _selectedTask;

  final List<String> _motivationalQuotes = [
    'Deep focus produces outstanding results.',
    'Small consistent efforts lead to massive success.',
    'Put your phone on silent and own this focus session.',
    'Discipline is choosing between what you want now and what you want most.',
    'One focused hour is worth three distracted hours.',
  ];
  int _quoteIndex = 0;

  @override
  void initState() {
    super.initState();
    _selectedTask = widget.initialTask;
    _selectedMinutes = 25;
    _remainingSeconds = _selectedMinutes * 60;
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  void _selectPreset(int minutes) {
    if (_isRunning) return;
    setState(() {
      _selectedMinutes = minutes;
      _remainingSeconds = minutes * 60;
      _quoteIndex = (_quoteIndex + 1) % _motivationalQuotes.length;
    });
  }

  Future<void> _showCustomTimerDialog() async {
    final controller = TextEditingController(
      text: _customMinutes != null ? '$_customMinutes' : '',
    );
    final formKey = GlobalKey<FormState>();

    await showDialog(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Row(
          children: [
            Icon(Icons.timer_outlined, color: AppTheme.primaryIndigo),
            SizedBox(width: 8),
            Text('Custom Focus Timer'),
          ],
        ),
        content: Form(
          key: formKey,
          child: Column(
            mainAxisSize: MainAxisSize.min,
            crossAxisAlignment: CrossAxisAlignment.start,
            children: [
              const Text('Enter duration in minutes:'),
              const SizedBox(height: 12),
              TextFormField(
                controller: controller,
                autofocus: true,
                keyboardType: TextInputType.number,
                inputFormatters: [FilteringTextInputFormatter.digitsOnly],
                decoration: const InputDecoration(
                  hintText: 'e.g. 30',
                  suffixText: 'min',
                  prefixIcon: Icon(Icons.hourglass_top_rounded),
                ),
                validator: (v) {
                  final val = int.tryParse(v?.trim() ?? '');
                  if (val == null || val <= 0) {
                    return 'Please enter minutes greater than 0';
                  }
                  if (val > 720) {
                    return 'Maximum duration is 720 minutes (12h)';
                  }
                  return null;
                },
              ),
              const SizedBox(height: 14),
              const Text(
                'Quick presets:',
                style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600),
              ),
              const SizedBox(height: 6),
              Wrap(
                spacing: 6,
                runSpacing: 6,
                children: [10, 20, 30, 90, 120].map((mins) {
                  return ActionChip(
                    label: Text('${mins}m'),
                    onPressed: () {
                      controller.text = '$mins';
                    },
                  );
                }).toList(),
              ),
            ],
          ),
        ),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx),
            child: const Text('Cancel'),
          ),
          ElevatedButton(
            onPressed: () {
              if (formKey.currentState?.validate() ?? false) {
                final mins = int.parse(controller.text.trim());
                Navigator.pop(ctx);
                setState(() {
                  _customMinutes = mins;
                });
                _selectPreset(mins);
              }
            },
            style: ElevatedButton.styleFrom(
              backgroundColor: AppTheme.primaryIndigo,
            ),
            child: const Text('Set Timer'),
          ),
        ],
      ),
    );
  }

  void _toggleTimer() {
    if (_isRunning) {
      _pauseTimer();
    } else {
      _startTimer();
    }
  }

  void _startTimer() {
    setState(() => _isRunning = true);
    HapticFeedback.lightImpact();

    _timer = Timer.periodic(const Duration(seconds: 1), (timer) {
      if (_remainingSeconds > 0) {
        setState(() => _remainingSeconds--);
      } else {
        _timer?.cancel();
        _onSessionComplete();
      }
    });
  }

  void _pauseTimer() {
    _timer?.cancel();
    setState(() => _isRunning = false);
    HapticFeedback.lightImpact();
  }

  void _resetTimer() {
    _timer?.cancel();
    setState(() {
      _isRunning = false;
      _remainingSeconds = _selectedMinutes * 60;
    });
    HapticFeedback.mediumImpact();
  }

  Future<void> _onSessionComplete() async {
    setState(() => _isRunning = false);
    HapticFeedback.heavyImpact();

    if (_selectedTask != null && _selectedTask!.id != null) {
      await context.read<TaskProvider>().completeTask(_selectedTask!.id!);
    }

    if (!mounted) return;

    await showCelebrationDialog(
      context: context,
      title: 'Session Completed! 🎉',
      subtitle: _selectedTask != null
          ? 'Great job! Finished focus session for "${_selectedTask!.title}".'
          : 'Great job! You completed your $_selectedMinutes minute focus session.',
      durationMinutes: _selectedMinutes,
      onConfirm: () {
        if (mounted) Navigator.pop(context);
      },
    );
  }

  String _formatTime() {
    final m = _remainingSeconds ~/ 60;
    final s = _remainingSeconds % 60;
    return '${m.toString().padLeft(2, '0')}:${s.toString().padLeft(2, '0')}';
  }

  @override
  Widget build(BuildContext context) {
    final ax = AstryxThemeData.of(context);
    final taskProvider = context.watch<TaskProvider>();
    final availableTasks = taskProvider.todayTasks
        .where((t) => !t.isCompleted && !t.isSkipped)
        .toList();

    final totalSeconds = _selectedMinutes * 60;
    final progress = totalSeconds > 0
        ? (1.0 - (_remainingSeconds / totalSeconds)).clamp(0.0, 1.0)
        : 0.0;

    return Scaffold(
      appBar: AppBar(
        title: const Text('Focus Mode'),
        actions: [
          IconButton(
            icon: const Icon(Icons.refresh_rounded),
            onPressed: _resetTimer,
            tooltip: 'Reset Timer',
          ),
        ],
      ),
      body: SafeArea(
        child: SingleChildScrollView(
          padding: const EdgeInsets.symmetric(vertical: 12),
          child: Column(
            children: [
              // Task selector dropdown
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 20),
                child: DropdownButtonFormField<Task?>(
                  initialValue: _selectedTask,
                  isExpanded: true,
                  decoration: const InputDecoration(
                    labelText: 'Focusing on task (optional)',
                    prefixIcon: Icon(Icons.task_alt_rounded),
                  ),
                  items: [
                    const DropdownMenuItem<Task?>(
                      value: null,
                      child: Text('General Focus Session'),
                    ),
                    ...availableTasks.map(
                      (t) => DropdownMenuItem<Task?>(
                        value: t,
                        child: Text(
                          '${t.title} (${t.startTime})',
                          overflow: TextOverflow.ellipsis,
                        ),
                      ),
                    ),
                  ],
                  onChanged: _isRunning
                      ? null
                      : (task) => setState(() => _selectedTask = task),
                ),
              ),

              const SizedBox(height: 12),

              // Elevated Astryx focus dial card
              AstryxCard(
                margin: const EdgeInsets.symmetric(horizontal: 20),
                padding: const EdgeInsets.symmetric(vertical: 18, horizontal: 18),
                elevation: AstryxElevation.med,
                customBorderColor: _isRunning ? ax.accent.withValues(alpha: 0.4) : null,
                child: Column(
                  children: [
                    Stack(
                      alignment: Alignment.center,
                      children: [
                        SizedBox(
                          width: 176,
                          height: 176,
                          child: CircularProgressIndicator(
                            value: progress,
                            strokeWidth: 8,
                            backgroundColor: ax.track,
                            valueColor: AlwaysStoppedAnimation(ax.accent),
                          ),
                        ),
                        Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Text(
                              _formatTime(),
                              style: TextStyle(
                                fontSize: 40,
                                fontWeight: FontWeight.w800,
                                letterSpacing: 1.5,
                                color: ax.textPrimary,
                              ),
                            ),
                            const SizedBox(height: 6),
                            AstryxBadge(
                              label: _isRunning ? 'FOCUSING' : 'READY',
                              tone: _isRunning ? AstryxTone.accent : AstryxTone.neutral,
                              showStatusDot: _isRunning,
                              isPulsing: _isRunning,
                              isCompact: true,
                            ),
                          ],
                        ),
                      ],
                    ),
                    const SizedBox(height: 14),
                    Text(
                      '“${_motivationalQuotes[_quoteIndex]}”',
                      style: TextStyle(
                        fontSize: 13,
                        fontStyle: FontStyle.italic,
                        color: ax.textSecondary,
                        height: 1.35,
                      ),
                      textAlign: TextAlign.center,
                    ),
                  ],
                ),
              ),

              const SizedBox(height: 12),

              // Preset & Custom duration chips
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 16),
                child: Wrap(
                  spacing: 8,
                  runSpacing: 8,
                  alignment: WrapAlignment.center,
                  children: [
                    ..._presetMinutes.map((m) {
                      final isSelected =
                          _selectedMinutes == m && _customMinutes == null;
                      final isBreak = m <= 15;
                      return ChoiceChip(
                        label: Text(isBreak ? '${m}m Break' : '${m}m Study'),
                        selected: isSelected,
                        onSelected: _isRunning
                            ? null
                            : (_) {
                                setState(() => _customMinutes = null);
                                _selectPreset(m);
                              },
                        selectedColor: ax.accentMuted,
                        side: BorderSide(
                          color: isSelected ? ax.accent : ax.border,
                        ),
                        labelStyle: TextStyle(
                          fontWeight:
                              isSelected ? FontWeight.w700 : FontWeight.w500,
                          color: isSelected ? ax.accent : ax.textPrimary,
                        ),
                      );
                    }),
                    ChoiceChip(
                      avatar: Icon(
                        Icons.edit_calendar_rounded,
                        size: 16,
                        color: _customMinutes != null
                            ? ax.accent
                            : ax.iconSecondary,
                      ),
                      label: Text(
                        _customMinutes != null
                            ? '${_customMinutes}m Custom'
                            : 'Custom',
                      ),
                      selected: _customMinutes != null,
                      onSelected:
                          _isRunning ? null : (_) => _showCustomTimerDialog(),
                      selectedColor: ax.accentMuted,
                      side: BorderSide(
                        color: _customMinutes != null ? ax.accent : ax.border,
                      ),
                      labelStyle: TextStyle(
                        fontWeight: _customMinutes != null
                            ? FontWeight.w700
                            : FontWeight.w500,
                        color:
                            _customMinutes != null ? ax.accent : ax.textPrimary,
                      ),
                    ),
                  ],
                ),
              ),

              const SizedBox(height: 18),

              // Controls
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 4),
                child: Row(
                  children: [
                    Expanded(
                      child: PrimaryButton(
                        label: _isRunning ? 'Pause' : 'Start Focus',
                        icon: _isRunning
                            ? Icons.pause_rounded
                            : Icons.play_arrow_rounded,
                        color: _isRunning
                            ? ax.tone(AstryxTone.warning).solid
                            : ax.accent,
                        onPressed: _toggleTimer,
                      ),
                    ),
                    if (_isRunning || _remainingSeconds < totalSeconds) ...[
                      const SizedBox(width: 12),
                      AstryxCard(
                        variant: AstryxCardVariant.tinted,
                        tone: AstryxTone.success,
                        padding: const EdgeInsets.all(10),
                        borderRadius: AstryxRadius.element,
                        onTap: _onSessionComplete,
                        child: Icon(
                          Icons.check_rounded,
                          color: ax.tone(AstryxTone.success).solid,
                        ),
                      ),
                    ],
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }
}
