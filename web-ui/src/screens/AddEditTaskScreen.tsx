import React, { useEffect, useState } from 'react';
import { ArrowLeft, Save, Shield, Trash2 } from 'lucide-react';
import type { AppSnapshot, TaskItem } from '../bridge/types';
import { sendToNative, subscribeHost, triggerHaptic } from '../bridge/client';
import { TouchTiltCard } from '../components/TouchTiltCard';
import { TactileButton } from '../components/TactileButton';
import { Switch3D } from '../components/Switch3D';
import { DialogModal } from '../components/Overlays';

const REPEAT_TYPES = ['Once', 'Daily', 'Weekdays', 'Weekly', 'Custom'];
const PRIORITIES = ['Normal', 'Important', 'Critical'];
const NOTIF_TYPES = ['Silent popup', 'Sound + vibration', 'Alarm-style reminder'];
const DAYS = [
  { n: 1, label: 'M' },
  { n: 2, label: 'T' },
  { n: 3, label: 'W' },
  { n: 4, label: 'T' },
  { n: 5, label: 'F' },
  { n: 6, label: 'S' },
  { n: 7, label: 'S' },
];

interface AddEditTaskScreenProps {
  snapshot: AppSnapshot;
  task: TaskItem | null;
  initialDate: string;
  onBack: () => void;
}

function defaultStartEnd(): { start: string; end: string } {
  const now = new Date();
  const hh = String(now.getHours()).padStart(2, '0');
  const mm = String(now.getMinutes()).padStart(2, '0');
  const endD = new Date(now.getTime() + 60 * 60 * 1000);
  return {
    start: `${hh}:${mm}`,
    end: `${String(endD.getHours()).padStart(2, '0')}:${String(endD.getMinutes()).padStart(2, '0')}`,
  };
}

export const AddEditTaskScreen: React.FC<AddEditTaskScreenProps> = ({
  snapshot,
  task,
  initialDate,
  onBack,
}) => {
  const defaults = defaultStartEnd();
  const [title, setTitle] = useState(task?.title ?? '');
  const [subject, setSubject] = useState(task?.subject ?? snapshot.constants.roleSubjects[0] ?? 'Study');
  const [date, setDate] = useState(task?.date ?? initialDate ?? snapshot.todayDate);
  const [startTime, setStartTime] = useState(task?.startTime ?? defaults.start);
  const [endTime, setEndTime] = useState(task?.endTime ?? defaults.end);
  const [repeatType, setRepeatType] = useState(task?.repeatType ?? 'Once');
  const [customDays, setCustomDays] = useState<number[]>(
    task?.repeatDays ? task.repeatDays.split(',').map((x) => Number(x)).filter((n) => n >= 1 && n <= 7) : [],
  );
  const [priority, setPriority] = useState(task?.priority ?? 'Normal');
  const [notificationType, setNotificationType] = useState(task?.notificationType ?? 'Sound + vibration');
  const [enableStudyLock, setEnableStudyLock] = useState(task?.enableStudyLock ?? false);
  const [notes, setNotes] = useState(task?.notes ?? '');
  const [error, setError] = useState<string | null>(null);
  const [conflicts, setConflicts] = useState<Array<{ title: string; time: string }> | null>(null);
  const [showDelete, setShowDelete] = useState(false);

  const canStudyLock = snapshot.constants.studyLockSubjects.includes(subject);

  useEffect(() => {
    return subscribeHost((msg) => {
      if (msg.type === 'TASK_SAVED') {
        triggerHaptic('confirm');
        onBack();
      } else if (msg.type === 'TASK_SAVE_ERROR') {
        triggerHaptic('reject');
        setError(msg.payload.message);
      } else if (msg.type === 'TASK_OVERLAP') {
        setConflicts(msg.payload.conflicts);
      }
    });
  }, [onBack]);

  const submit = (forceOverlap = false) => {
    if (!title.trim()) {
      setError('Please enter a task title');
      return;
    }
    setError(null);
    sendToNative({
      type: 'TASK_SAVE',
      payload: {
        id: task?.id ?? null,
        title: title.trim(),
        subject,
        date,
        startTime,
        endTime,
        repeatType,
        repeatDays: customDays.sort((a, b) => a - b).join(','),
        priority,
        notificationType,
        enableStudyLock: canStudyLock && enableStudyLock,
        notes: notes.trim(),
        forceOverlap,
      },
    });
  };

  return (
    <main className="screen-scroll screen-scroll-no-nav screen-stage">
      <div className="screen-container">
        <div className="sub-topbar">
          <button type="button" className="icon-btn" onClick={onBack} aria-label="Back">
            <ArrowLeft size={20} />
          </button>
          <h1 className="sub-topbar-title">{task ? 'Edit Task' : 'New Task'}</h1>
          {task && (
            <button
              type="button"
              className="icon-btn"
              aria-label="Delete task"
              onClick={() => setShowDelete(true)}
              style={{ color: 'var(--tone-danger)' }}
            >
              <Trash2 size={19} />
            </button>
          )}
        </div>

        <TouchTiltCard style={{ padding: 18 }} disabled>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
            <div>
              <label className="field-label" htmlFor="task-title">Title</label>
              <input
                id="task-title"
                className="glass-input"
                type="text"
                value={title}
                onChange={(e) => {
                  setTitle(e.target.value);
                  setError(null);
                }}
                placeholder="e.g. Organic Chemistry Revision"
              />
              {error && (
                <div style={{ color: 'var(--tone-danger)', fontSize: 12.5, fontWeight: 600, marginTop: 6 }}>
                  {error}
                </div>
              )}
            </div>

            <div>
              <label className="field-label" htmlFor="task-subject">Subject / Category</label>
              <select
                id="task-subject"
                className="glass-select"
                value={subject}
                onChange={(e) => {
                  setSubject(e.target.value);
                  if (!snapshot.constants.studyLockSubjects.includes(e.target.value)) {
                    setEnableStudyLock(false);
                  }
                }}
              >
                {snapshot.constants.roleSubjects.map((s) => (
                  <option key={s} value={s}>{s}</option>
                ))}
              </select>
            </div>

            {canStudyLock && (
              <div
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: 12,
                  padding: '12px 14px',
                  borderRadius: 16,
                  background: 'var(--tone-purple-soft)',
                  border: '1px solid color-mix(in srgb, var(--tone-purple) 28%, transparent)',
                }}
              >
                <Shield size={20} color="var(--tone-purple)" />
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ fontSize: 14, fontWeight: 700 }}>Prompt Study Lock</div>
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                    Ask to block distracting apps when this session starts
                  </div>
                </div>
                <Switch3D
                  checked={enableStudyLock}
                  onChange={setEnableStudyLock}
                  ariaLabel="Prompt Study Lock"
                />
              </div>
            )}

            <div>
              <label className="field-label" htmlFor="task-date">Date</label>
              <input
                id="task-date"
                className="glass-input num-tabular"
                type="date"
                value={date}
                onChange={(e) => setDate(e.target.value)}
              />
            </div>

            <div className="two-col-grid">
              <div>
                <label className="field-label" htmlFor="task-start">Start Time</label>
                <input
                  id="task-start"
                  className="glass-input num-tabular"
                  type="time"
                  value={startTime}
                  onChange={(e) => setStartTime(e.target.value)}
                />
              </div>
              <div>
                <label className="field-label" htmlFor="task-end">End Time</label>
                <input
                  id="task-end"
                  className="glass-input num-tabular"
                  type="time"
                  value={endTime}
                  onChange={(e) => setEndTime(e.target.value)}
                />
              </div>
            </div>

            <div>
              <span className="field-label">Repeat</span>
              <div className="chip-wrap">
                {REPEAT_TYPES.map((r) => (
                  <button
                    key={r}
                    type="button"
                    className="glass-chip"
                    data-selected={repeatType === r}
                    onClick={() => setRepeatType(r)}
                  >
                    {r}
                  </button>
                ))}
              </div>
              {repeatType === 'Custom' && (
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(7, 1fr)', gap: 6, marginTop: 10 }}>
                  {DAYS.map((d) => {
                    const sel = customDays.includes(d.n);
                    return (
                      <button
                        key={d.n}
                        type="button"
                        className="glass-chip"
                        data-selected={sel}
                        style={{ padding: 0, minHeight: 42 }}
                        onClick={() =>
                          setCustomDays((prev) =>
                            prev.includes(d.n) ? prev.filter((x) => x !== d.n) : [...prev, d.n],
                          )
                        }
                      >
                        {d.label}
                      </button>
                    );
                  })}
                </div>
              )}
            </div>

            <div>
              <span className="field-label">Priority</span>
              <div className="chip-wrap">
                {PRIORITIES.map((p) => (
                  <button
                    key={p}
                    type="button"
                    className="glass-chip"
                    data-selected={priority === p}
                    onClick={() => setPriority(p)}
                  >
                    {p}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <label className="field-label" htmlFor="task-notif">Notification Style</label>
              <select
                id="task-notif"
                className="glass-select"
                value={notificationType}
                onChange={(e) => setNotificationType(e.target.value)}
              >
                {NOTIF_TYPES.map((n) => (
                  <option key={n} value={n}>{n}</option>
                ))}
              </select>
            </div>

            <div>
              <label className="field-label" htmlFor="task-notes">Notes (optional)</label>
              <textarea
                id="task-notes"
                className="glass-textarea"
                value={notes}
                onChange={(e) => setNotes(e.target.value)}
                placeholder="Chapters, links, or checklist notes..."
              />
            </div>

            <TactileButton variant="primary" fullWidth haptic="confirm" onClick={() => submit(false)}>
              <Save size={17} />
              {task ? 'Save Changes' : 'Save Task'}
            </TactileButton>
          </div>
        </TouchTiltCard>
      </div>

      {conflicts && (
        <DialogModal title="Schedule Overlap" onClose={() => setConflicts(null)}>
          <p style={{ margin: '0 0 12px', fontSize: 14, color: 'var(--text-secondary)' }}>
            This task overlaps with:
          </p>
          <ul style={{ margin: '0 0 18px', paddingLeft: 18, color: 'var(--text-primary)', fontSize: 13.5 }}>
            {conflicts.map((c, i) => (
              <li key={i}>{c.title} ({c.time})</li>
            ))}
          </ul>
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
            <TactileButton variant="soft" onClick={() => setConflicts(null)}>Cancel</TactileButton>
            <TactileButton
              variant="primary"
              onClick={() => {
                setConflicts(null);
                submit(true);
              }}
            >
              Save Anyway
            </TactileButton>
          </div>
        </DialogModal>
      )}

      {showDelete && task && (
        <DialogModal title="Delete Task" onClose={() => setShowDelete(false)}>
          <p style={{ margin: '0 0 18px', fontSize: 14, color: 'var(--text-secondary)' }}>
            Delete &ldquo;{task.title}&rdquo; permanently?
          </p>
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
            <TactileButton variant="soft" onClick={() => setShowDelete(false)}>Cancel</TactileButton>
            <TactileButton
              variant="danger"
              haptic="reject"
              onClick={() => {
                sendToNative({ type: 'TASK_ACTION', payload: { action: 'delete', taskId: task.id } });
                setShowDelete(false);
                onBack();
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
