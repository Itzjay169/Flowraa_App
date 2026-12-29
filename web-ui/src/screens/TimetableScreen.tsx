import React, { useMemo, useState } from 'react';
import {
  AlertTriangle,
  BellOff,
  Calendar,
  CalendarDays,
  Check,
  Lock,
  Play,
  Plus,
  Timer,
  Trash2,
} from 'lucide-react';
import { Banner } from '@astryxdesign/core/Banner';
import type { AppSnapshot, TaskItem } from '../bridge/types';
import { sendToNative, triggerHaptic } from '../bridge/client';
import { TouchTiltCard } from '../components/TouchTiltCard';
import { TactileButton } from '../components/TactileButton';
import { DialogModal } from '../components/Overlays';

interface TimetableScreenProps {
  snapshot: AppSnapshot;
  onAddTask: (date: string) => void;
  onEditTask: (task: TaskItem) => void;
  onOpenFocus: (taskId: number) => void;
}

function getWeekDates(isoCenter: string): Array<{ iso: string; day: string; num: string }> {
  const base = new Date(`${isoCenter}T12:00:00`);
  const dayNames = ['Sun', 'Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat'];
  const list: Array<{ iso: string; day: string; num: string }> = [];
  for (let offset = -3; offset <= 3; offset++) {
    const d = new Date(base);
    d.setDate(base.getDate() + offset);
    const y = d.getFullYear();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const dd = String(d.getDate()).padStart(2, '0');
    list.push({ iso: `${y}-${m}-${dd}`, day: dayNames[d.getDay()], num: dd });
  }
  return list;
}

export const TimetableScreen: React.FC<TimetableScreenProps> = ({
  snapshot,
  onAddTask,
  onEditTask,
  onOpenFocus,
}) => {
  const [subject, setSubject] = useState('All');
  const [pendingDelete, setPendingDelete] = useState<TaskItem | null>(null);

  const selectedDate = snapshot.timetable.selectedDate || snapshot.todayDate;
  const week = useMemo(() => getWeekDates(selectedDate), [selectedDate]);
  const subjects = useMemo(() => {
    const unique = new Set<string>(['All']);
    snapshot.timetable.tasks.forEach((t) => {
      if (t.subject) unique.add(t.subject);
    });
    return Array.from(unique);
  }, [snapshot.timetable.tasks]);

  const filtered = snapshot.timetable.tasks.filter(
    (t) => subject === 'All' || t.subject === subject,
  );
  const doneCount = snapshot.timetable.tasks.filter((t) => t.isCompleted).length;
  const totalCount = snapshot.timetable.tasks.length;
  const pct = totalCount > 0 ? Math.round((doneCount / totalCount) * 100) : 0;

  return (
    <main className="screen-scroll screen-stage">
      <div className="screen-container">
        <header style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10 }}>
          <div>
            <h1 style={{ margin: 0, fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: '1.65rem', letterSpacing: '-0.03em' }}>
              Timetable
            </h1>
            <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 2 }}>
              {snapshot.timetable.selectedDateLabel}
              {totalCount > 0 ? `, ${doneCount}/${totalCount} completed (${pct}%)` : ''}
            </div>
          </div>

          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <label className="icon-btn" aria-label="Pick date" style={{ position: 'relative' }}>
              <Calendar size={19} />
              <input
                type="date"
                value={selectedDate}
                onChange={(e) => {
                  if (e.target.value) {
                    sendToNative({ type: 'TIMETABLE_LOAD', payload: { date: e.target.value } });
                  }
                }}
                style={{ position: 'absolute', inset: 0, opacity: 0, cursor: 'pointer' }}
              />
            </label>
            <TactileButton
              variant="soft"
              onClick={() => {
                setSubject('All');
                sendToNative({ type: 'TIMETABLE_LOAD', payload: { date: snapshot.todayDate } });
              }}
              style={{ minHeight: 48, padding: '0 14px' }}
            >
              Today
            </TactileButton>
          </div>
        </header>

        {/* Week strip */}
        <div
          style={{
            display: 'grid',
            gridTemplateColumns: 'repeat(7, minmax(0, 1fr))',
            gap: 6,
          }}
        >
          {week.map((w) => {
            const active = w.iso === selectedDate;
            const isToday = w.iso === snapshot.todayDate;
            return (
              <button
                key={w.iso}
                type="button"
                onClick={() => {
                  triggerHaptic('tick');
                  sendToNative({ type: 'TIMETABLE_LOAD', payload: { date: w.iso } });
                }}
                style={{
                  minHeight: 62,
                  borderRadius: 16,
                  border: active
                    ? '1px solid color-mix(in srgb, var(--accent) 55%, transparent)'
                    : '1px solid var(--border-subtle)',
                  background: active
                    ? 'linear-gradient(155deg, var(--accent), var(--accent-deep))'
                    : 'var(--bg-glass)',
                  color: active ? 'var(--on-accent)' : 'var(--text-primary)',
                  boxShadow: active ? '0 8px 18px var(--accent-glow)' : 'var(--shadow-low)',
                  display: 'flex',
                  flexDirection: 'column',
                  alignItems: 'center',
                  justifyContent: 'center',
                  gap: 2,
                  cursor: 'pointer',
                  transition: 'transform 140ms var(--ease-out)',
                }}
              >
                <span style={{ fontSize: 10.5, fontWeight: 600, opacity: active ? 0.9 : 0.65 }}>
                  {w.day}
                </span>
                <span className="num-tabular" style={{ fontSize: 15.5, fontWeight: 800 }}>
                  {w.num}
                </span>
                {isToday && !active && (
                  <span style={{ width: 5, height: 5, borderRadius: '50%', background: 'var(--accent)' }} />
                )}
              </button>
            );
          })}
        </div>

        {!snapshot.permissions.notification && (
          <Banner
            status="warning"
            title="Notifications disabled"
            description="Enable notifications to hear task reminders."
            endContent={
              <TactileButton
                variant="soft"
                onClick={() => sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'notification' } })}
              >
                <BellOff size={15} />
                Enable
              </TactileButton>
            }
          />
        )}

        {!snapshot.permissions.exactAlarm && (
          <Banner
            status="warning"
            title="Exact alarms needed"
            description="Allow Alarms & reminders for exact minute alerts."
            endContent={
              <TactileButton
                variant="soft"
                onClick={() => sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'exactAlarm' } })}
              >
                <AlertTriangle size={15} />
                Allow
              </TactileButton>
            }
          />
        )}

        {subjects.length > 1 && (
          <div className="chip-row">
            {subjects.map((s) => (
              <button
                key={s}
                type="button"
                className="glass-chip"
                data-selected={subject === s}
                onClick={() => {
                  triggerHaptic('tick');
                  setSubject(s);
                }}
              >
                {s}
              </button>
            ))}
          </div>
        )}

        {filtered.length === 0 ? (
          <TouchTiltCard
            style={{
              padding: '30px 20px',
              textAlign: 'center',
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              gap: 10,
            }}
          >
            <div className="icon-well" style={{ width: 58, height: 58, borderRadius: 18, background: 'var(--accent-soft)', color: 'var(--accent)' }}>
              <CalendarDays size={26} />
            </div>
            <div style={{ fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 17 }}>
              Nothing scheduled
            </div>
            <div style={{ fontSize: 13.5, color: 'var(--text-secondary)', maxWidth: 260 }}>
              Plan a task for {snapshot.timetable.selectedDateLabel}.
            </div>
            <div style={{ marginTop: 4 }}>
              <TactileButton variant="primary" onClick={() => onAddTask(selectedDate)}>
                <Plus size={17} />
                Add Task
              </TactileButton>
            </div>
          </TouchTiltCard>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {filtered.map((task) => {
              const color = task.isCompleted
                ? 'var(--tone-success)'
                : task.isRunning
                  ? 'var(--tone-info)'
                  : task.isMissed
                    ? 'var(--tone-danger)'
                    : task.priority === 'Critical'
                      ? 'var(--tone-danger)'
                      : task.priority === 'Important'
                        ? 'var(--tone-warning)'
                        : 'var(--accent)';
              return (
                <TouchTiltCard key={task.id} onClick={() => onEditTask(task)} style={{ padding: 14 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                    <div style={{ width: 4, alignSelf: 'stretch', minHeight: 44, borderRadius: 999, background: color, flexShrink: 0 }} />
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ fontFamily: 'var(--font-heading)', fontWeight: 700, fontSize: 15, textDecoration: task.isCompleted ? 'line-through' : 'none', color: task.isCompleted ? 'var(--text-muted)' : 'var(--text-primary)' }}>
                        {task.title}
                      </div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginTop: 4, fontSize: 12, color: 'var(--text-secondary)', flexWrap: 'wrap' }}>
                        <span className="num-tabular">{task.startTime} – {task.endTime}</span>
                        {task.subject && <span>{task.subject}</span>}
                        {task.priority !== 'Normal' && (
                          <span className="status-pill" style={{ background: 'var(--tone-warning-soft)', color: 'var(--tone-warning)' }}>
                            {task.priority}
                          </span>
                        )}
                        {task.enableStudyLock && (
                          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 3, color: 'var(--tone-purple)', fontWeight: 600 }}>
                            <Lock size={11} /> Lock
                          </span>
                        )}
                      </div>
                    </div>
                  </div>
                  <div
                    style={{ display: 'flex', gap: 8, marginTop: 12, paddingTop: 10, borderTop: '1px solid var(--border-subtle)', justifyContent: 'flex-end' }}
                    onClick={(e) => e.stopPropagation()}
                  >
                    {task.isUpcoming && (
                      <TactileButton
                        variant="soft"
                        onClick={() => sendToNative({ type: 'TASK_ACTION', payload: { action: 'start', taskId: task.id } })}
                        style={{ minHeight: 44, padding: '0 12px', fontSize: 13 }}
                      >
                        <Play size={14} /> Start
                      </TactileButton>
                    )}
                    {!task.isCompleted && (
                      <TactileButton
                        variant={task.isRunning ? 'success' : 'soft'}
                        haptic="confirm"
                        onClick={() => sendToNative({ type: 'TASK_ACTION', payload: { action: 'complete', taskId: task.id } })}
                        style={{ minHeight: 44, padding: '0 12px', fontSize: 13 }}
                      >
                        <Check size={14} /> Done
                      </TactileButton>
                    )}
                    <TactileButton
                      variant="soft"
                      ariaLabel={`Focus on ${task.title}`}
                      onClick={() => onOpenFocus(task.id)}
                      style={{ width: 44, minHeight: 44, padding: 0 }}
                    >
                      <Timer size={16} />
                    </TactileButton>
                    <TactileButton
                      variant="soft"
                      ariaLabel={`Delete ${task.title}`}
                      onClick={() => setPendingDelete(task)}
                      style={{ width: 44, minHeight: 44, padding: 0, color: 'var(--tone-danger)' }}
                    >
                      <Trash2 size={16} />
                    </TactileButton>
                  </div>
                </TouchTiltCard>
              );
            })}
          </div>
        )}
      </div>

      {filtered.length > 0 && (
        <button type="button" className="fab" aria-label="Add task" onClick={() => onAddTask(selectedDate)}>
          <Plus size={25} />
        </button>
      )}

      {pendingDelete && (
        <DialogModal title="Delete Task" onClose={() => setPendingDelete(null)}>
          <p style={{ margin: '0 0 18px', fontSize: 14, color: 'var(--text-secondary)' }}>
            Remove &ldquo;{pendingDelete.title}&rdquo; from your schedule?
          </p>
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
            <TactileButton variant="soft" onClick={() => setPendingDelete(null)}>Cancel</TactileButton>
            <TactileButton
              variant="danger"
              haptic="reject"
              onClick={() => {
                sendToNative({ type: 'TASK_ACTION', payload: { action: 'delete', taskId: pendingDelete.id } });
                setPendingDelete(null);
              }}
            >
              Delete
            </TactileButton>
          </div>
        </DialogModal>
      )}
    </main>
  );
};
