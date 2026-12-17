/// Timetable screen with daily timeline and weekly calendar selector — Astryx edition.
library;

import 'package:flutter/material.dart';
import 'package:provider/provider.dart';
import 'package:flowra/design_system/astryx.dart';
import 'package:flowra/models/task.dart';
import 'package:flowra/providers/task_provider.dart';
import 'package:flowra/providers/settings_provider.dart';
import 'package:flowra/screens/add_edit_task_screen.dart';
import 'package:flowra/screens/study_focus_screen.dart';
import 'package:flowra/utils/constants.dart';
import 'package:flowra/utils/helpers.dart';
import 'package:flowra/widgets/common_widgets.dart';

class TimetableScreen extends StatefulWidget {
  const TimetableScreen({super.key});

  @override
  State<TimetableScreen> createState() => _TimetableScreenState();
}

class _TimetableScreenState extends State<TimetableScreen> {
  DateTime _selectedDate = DateTime.now();
  List<Task> _selectedDayTasks = [];
  bool _isLoading = false;
  String _selectedSubject = 'All';

  @override
  void initState() {
    super.initState();
    _loadTasks();
  }

  Future<void> _loadTasks() async {
    setState(() => _isLoading = true);
    final taskProvider = context.read<TaskProvider>();
    _selectedDayTasks = await taskProvider.getTasksForDate(_selectedDate);
    setState(() => _isLoading = false);
  }

  void _selectDate(DateTime date) {
    setState(() => _selectedDate = date);
    _loadTasks();
  }

  Future<void> _pickCustomDate() async {
    final picked = await showDatePicker(
      context: context,
      initialDate: _selectedDate,
      firstDate: DateTime.now().subtract(const Duration(days: 365)),
      lastDate: DateTime.now().add(const Duration(days: 365)),
    );
    if (picked != null) {
      _selectDate(picked);
    }
  }

  @override
  Widget build(BuildContext context) {
    final settings = context.watch<SettingsProvider>();
    final ax = AstryxThemeData.of(context);
    final errColor = ax.tone(AstryxTone.error).solid;

    final filteredTasks = _selectedSubject == 'All'
        ? _selectedDayTasks
        : _selectedDayTasks
            .where((t) => t.subject == _selectedSubject)
            .toList();

    return Scaffold(
      appBar: AppBar(
        title: const Text('Timetable'),
        actions: [
          IconButton(
            icon: const Icon(Icons.calendar_month_rounded),
            onPressed: _pickCustomDate,
            tooltip: 'Pick Date',
          ),
          IconButton(
            icon: const Icon(Icons.today_rounded),
            onPressed: () => _selectDate(DateTime.now()),
            tooltip: 'Go to Today',
          ),
        ],
      ),
      body: Column(
        children: [
          PermissionBanner(
            showNotificationWarning: !settings.hasNotificationPermission,
            showExactAlarmWarning: !settings.hasExactAlarmPermission,
            onFixNotification: () async {
              final granted = await settings.requestNotificationPermission();
              if (granted && context.mounted) {
                await context.read<TaskProvider>().rescheduleAllNotifications();
              }
            },
            onFixAlarm: () async {
              final granted = await settings.requestExactAlarmPermission();
              if (granted && context.mounted) {
                await context.read<TaskProvider>().rescheduleAllNotifications();
              }
            },
          ),

          // Week day strip inside Astryx card container
          _buildWeekSelector(ax),

          // Date header & completion badge
          Padding(
            padding: const EdgeInsets.symmetric(
              horizontal: AstryxSpacing.base,
              vertical: AstryxSpacing.sm,
            ),
            child: Row(
              mainAxisAlignment: MainAxisAlignment.spaceBetween,
              children: [
                Text(
                  DateTimeHelper.isToday(_selectedDate)
                      ? 'Today'
                      : DateTimeHelper.formatDate(_selectedDate),
                  style: TextStyle(
                    fontSize: 18,
                    fontWeight: FontWeight.w700,
                    color: ax.textPrimary,
                    letterSpacing: -0.2,
                  ),
                ),
                if (_selectedDayTasks.isNotEmpty) _buildCompletionChip(),
              ],
            ),
          ),

          // Subject filter chips
          SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            physics: const BouncingScrollPhysics(),
            padding: const EdgeInsets.symmetric(
              horizontal: AstryxSpacing.base,
              vertical: AstryxSpacing.xs,
            ),
            child: Row(
              children: ['All', ...AppConstants.taskSubjects].map((subj) {
                final isSelected = _selectedSubject == subj;
                return Padding(
                  padding: const EdgeInsets.only(right: AstryxSpacing.s6),
                  child: GestureDetector(
                    onTap: () => setState(() => _selectedSubject = subj),
                    child: AnimatedContainer(
                      duration: AstryxMotion.fast,
                      curve: AstryxMotion.standard,
                      padding: const EdgeInsets.symmetric(
                        horizontal: 12,
                        vertical: 7,
                      ),
                      decoration: BoxDecoration(
                        color: isSelected ? ax.accent : ax.bgCard,
                        borderRadius: BorderRadius.circular(AstryxRadius.full),
                        border: Border.all(
                          color: isSelected ? ax.accent : ax.border,
                          width: 1.0,
                        ),
                      ),
                      child: ScrollingButtonLabel(
                        text: subj,
                        maxWidth: 105,
                        autoScroll: true,
                        style: TextStyle(
                          fontSize: 12.5,
                          fontWeight:
                              isSelected ? FontWeight.w700 : FontWeight.w500,
                          color: isSelected ? ax.onAccent : ax.textSecondary,
                        ),
                      ),
                    ),
                  ),
                );
              }).toList(),
            ),
          ),

          const SizedBox(height: AstryxSpacing.xs),

          // Tasks list
          Expanded(
            child: _isLoading
                ? const Center(child: CircularProgressIndicator())
                : _selectedDayTasks.isEmpty
                    ? EmptyState(
                        title: 'No tasks',
                        subtitle: 'No study sessions scheduled for this day',
                        icon: Icons.event_note_rounded,
                        buttonLabel: 'Add Task',
                        onAction: _addTask,
                      )
                    : filteredTasks.isEmpty
                        ? EmptyState(
                            title: 'No $_selectedSubject tasks',
                            subtitle:
                                'No study sessions found under this subject filter',
                            icon: Icons.filter_alt_off_rounded,
                            buttonLabel: 'Show All',
                            onAction: () =>
                                setState(() => _selectedSubject = 'All'),
                          )
                        : RefreshIndicator(
                            onRefresh: _loadTasks,
                            child: ListView.builder(
                              padding: const EdgeInsets.only(bottom: 100),
                              itemCount: filteredTasks.length,
                              itemBuilder: (context, index) {
                                final task = filteredTasks[index];
                                return Dismissible(
                                  key: Key('task_${task.id}'),
                                  direction: DismissDirection.endToStart,
                                  background: Container(
                                    alignment: Alignment.centerRight,
                                    padding: const EdgeInsets.only(right: 24),
                                    color: errColor,
                                    child: const Icon(Icons.delete_rounded,
                                        color: Colors.white),
                                  ),
                                  confirmDismiss: (_) => _confirmDelete(task),
                                  onDismissed: (_) async {
                                    await context
                                        .read<TaskProvider>()
                                        .deleteTask(task.id!);
                                    _loadTasks();
                                  },
                                  child: TaskCard(
                                    task: task,
                                    onTap: () => _editTask(task),
                                    onFocus: () {
                                      Navigator.push(
                                        context,
                                        MaterialPageRoute(
                                          builder: (_) =>
                                              StudyFocusScreen(initialTask: task),
                                        ),
                                      ).then((_) => _loadTasks());
                                    },
                                    onStart: task.isUpcoming
                                        ? () async {
                                            await context
                                                .read<TaskProvider>()
                                                .startTask(task.id!);
                                            _loadTasks();
                                          }
                                        : null,
                                    onComplete: task.isRunning
                                        ? () async {
                                            await context
                                                .read<TaskProvider>()
                                                .completeTask(task.id!);
                                            _loadTasks();
                                          }
                                        : null,
                                  ),
                                );
                              },
                            ),
                          ),
          ),
        ],
      ),
      floatingActionButton: FloatingActionButton(
        onPressed: _addTask,
        child: const Icon(Icons.add_rounded),
      ),
    );
  }

  Widget _buildWeekSelector(AstryxThemeData ax) {
    final weekDays = DateTimeHelper.getDaysInWeek(_selectedDate);

    return AstryxCard(
      margin: const EdgeInsets.fromLTRB(
        AstryxSpacing.base,
        AstryxSpacing.xs,
        AstryxSpacing.base,
        AstryxSpacing.xs,
      ),
      padding: const EdgeInsets.symmetric(
        horizontal: AstryxSpacing.xs + 2,
        vertical: AstryxSpacing.sm,
      ),
      child: Row(
        children: weekDays.map((day) {
          final isSelected = day.day == _selectedDate.day &&
              day.month == _selectedDate.month &&
              day.year == _selectedDate.year;
          final isToday = DateTimeHelper.isToday(day);

          return Expanded(
            child: GestureDetector(
              onTap: () => _selectDate(day),
              child: AnimatedContainer(
                duration: AstryxMotion.fast,
                curve: AstryxMotion.standard,
                margin: const EdgeInsets.symmetric(horizontal: 2),
                padding: const EdgeInsets.symmetric(vertical: 8),
                decoration: BoxDecoration(
                  color: isSelected
                      ? ax.accent
                      : isToday
                          ? ax.accentMuted
                          : Colors.transparent,
                  borderRadius: BorderRadius.circular(AstryxRadius.element),
                  border: isToday && !isSelected
                      ? Border.all(color: ax.accent.withValues(alpha: 0.45), width: 1.0)
                      : null,
                ),
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Text(
                      DateTimeHelper.formatDayOfWeekShort(day),
                      style: TextStyle(
                        fontSize: 11,
                        fontWeight: FontWeight.w600,
                        color: isSelected ? ax.onAccent : ax.textSecondary,
                      ),
                    ),
                    const SizedBox(height: 3),
                    Text(
                      '${day.day}',
                      style: TextStyle(
                        fontSize: 16,
                        fontWeight: FontWeight.w700,
                        color: isSelected ? ax.onAccent : ax.textPrimary,
                      ),
                    ),
                  ],
                ),
              ),
            ),
          );
        }).toList(),
      ),
    );
  }

  Widget _buildCompletionChip() {
    final completed = _selectedDayTasks.where((t) => t.isCompleted).length;
    final total = _selectedDayTasks.length;
    final percent = total > 0 ? (completed / total * 100).round() : 0;

    return AstryxBadge(
      label: '$completed/$total done ($percent%)',
      tone: AstryxTone.success,
      icon: Icons.check_circle_rounded,
      isCompact: true,
    );
  }

  Future<void> _addTask() async {
    final result = await Navigator.push<bool>(
      context,
      MaterialPageRoute(
        builder: (_) => AddEditTaskScreen(
          task: Task(
            title: '',
            startTime: DateTimeHelper.formatTimeForDb(DateTime.now()),
            endTime: DateTimeHelper.formatTimeForDb(
                DateTime.now().add(const Duration(hours: 1))),
            date: DateTimeHelper.formatDateForDb(_selectedDate),
            createdAt: DateTime.now().toIso8601String(),
            updatedAt: DateTime.now().toIso8601String(),
          ),
        ),
      ),
    );
    if (result == true) _loadTasks();
  }

  Future<void> _editTask(Task task) async {
    final result = await Navigator.push<bool>(
      context,
      MaterialPageRoute(builder: (_) => AddEditTaskScreen(task: task)),
    );
    if (result == true) _loadTasks();
  }

  Future<bool?> _confirmDelete(Task task) async {
    final ax = AstryxThemeData.of(context);
    return showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Delete Task'),
        content: Text('Delete "${task.title}"?'),
        actions: [
          TextButton(
            onPressed: () => Navigator.pop(ctx, false),
            child: const Text('Cancel'),
          ),
          AstryxButton(
            label: 'Delete',
            variant: AstryxButtonVariant.destructive,
            size: AstryxButtonSize.sm,
            onPressed: () => Navigator.pop(ctx, true),
            customColor: ax.tone(AstryxTone.error).solid,
          ),
        ],
      ),
    );
  }
}
