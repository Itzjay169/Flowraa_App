import React, { useEffect, useMemo, useRef, useState } from 'react';
import { ArrowLeft, Check, Pause, Play, RotateCcw, SlidersHorizontal } from 'lucide-react';
import type { AppSnapshot } from '../bridge/types';
import { sendToNative, triggerHaptic } from '../bridge/client';
import { TouchTiltCard } from '../components/TouchTiltCard';
import { TactileButton } from '../components/TactileButton';
import { Scene3DStage } from '../components/Scene3DStage';
import { DialogModal } from '../components/Overlays';

const PRESETS = [5, 15, 25, 45, 60];
const CUSTOM_QUICK = [10, 20, 30, 90, 120];
const QUOTES = [
  'Deep focus produces outstanding results.',
  'Small consistent efforts compound quickly.',
  'Protect this block and finish what matters.',
  'Discipline chooses what you want most.',
];

function fmt(sec: number): string {
  const s = Math.max(0, Math.floor(sec));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const r = s % 60;
  const pad = (n: number) => String(n).padStart(2, '0');
  return h > 0 ? `${pad(h)}:${pad(m)}:${pad(r)}` : `${pad(m)}:${pad(r)}`;
}

export const StudyFocusScreen: React.FC<{
  snapshot: AppSnapshot;
  initialTaskId: number | null;
  isPaused: boolean;
  onBack: () => void;
}> = ({ snapshot, initialTaskId, isPaused, onBack }) => {
  const [selectedTaskId, setSelectedTaskId] = useState<number | null>(initialTaskId);
  const [minutes, setMinutes] = useState(25);
  const [remaining, setRemaining] = useState(25 * 60);
  const [isRunning, setIsRunning] = useState(false);
  const [quoteIdx, setQuoteIdx] = useState(0);
  const [showCustom, setShowCustom] = useState(false);
  const [customInput, setCustomInput] = useState('30');
  const endEpochRef = useRef<number | null>(null);

  const reduceMotion = snapshot.device.reduceMotion || snapshot.device.batterySaver;
  const lowEndTier = snapshot.device.lowEndTier || snapshot.device.batterySaver;
  const accentHex = useMemo(
    () => getComputedStyle(document.documentElement).getPropertyValue('--accent').trim() || 'rebeccapurple',
    [snapshot.preset, snapshot.isDark],
  );
  const secondaryHex = useMemo(
    () => getComputedStyle(document.documentElement).getPropertyValue('--orb-secondary').trim() || 'white',
    [snapshot.preset, snapshot.isDark],
  );

  const activeTasks = useMemo(
    () => snapshot.todayTasks.filter((t) => !t.isCompleted && !t.isSkipped),
    [snapshot.todayTasks],
  );

  useEffect(() => {
    if (!isRunning) {
      endEpochRef.current = null;
      return;
    }
    if (endEpochRef.current === null) {
      endEpochRef.current = Date.now() + remaining * 1000;
    }
    const id = window.setInterval(() => {
      const left = Math.max(0, Math.round(((endEpochRef.current ?? Date.now()) - Date.now()) / 1000));
      setRemaining(left);
      if (left <= 0) {
        setIsRunning(false);
        endEpochRef.current = null;
        triggerHaptic('confirm');
        sendToNative({
          type: 'FOCUS_COMPLETE',
          payload: { taskId: selectedTaskId, durationMinutes: minutes },
        });
      }
    }, 500);
    return () => window.clearInterval(id);
  }, [isRunning, minutes, remaining, selectedTaskId]);

  const totalSec = minutes * 60;
  const progress = totalSec > 0 ? Math.max(0, Math.min(1, 1 - remaining / totalSec)) : 0;
  const canCompleteEarly = isRunning || remaining < totalSec;

  const pickMinutes = (m: number) => {
    if (isRunning) return;
    triggerHaptic('tick');
    setMinutes(m);
    setRemaining(m * 60);
    setQuoteIdx((q) => (q + 1) % QUOTES.length);
  };

  return (
    <main className="screen-scroll screen-scroll-no-nav screen-stage">
      <div className="screen-container">
        <div className="sub-topbar">
          <button type="button" className="icon-btn" onClick={onBack} aria-label="Back">
            <ArrowLeft size={20} />
          </button>
          <h1 className="sub-topbar-title">Focus Timer</h1>
          <button
            type="button"
            className="icon-btn"
            aria-label="Custom duration"
            disabled={isRunning}
            onClick={() => setShowCustom(true)}
          >
            <SlidersHorizontal size={18} />
          </button>
        </div>

        <TouchTiltCard className="glass-card-hero" style={{ padding: '24px 20px', textAlign: 'center', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12 }}>
          <Scene3DStage
            kind="focus"
            size={172}
            accentHex={accentHex}
            secondaryHex={secondaryHex}
            progress={progress}
            active={isRunning}
            paused={isPaused}
            isDark={snapshot.isDark}
            reduceMotion={reduceMotion}
            lowEndTier={lowEndTier}
          />

          <div
            className="num-tabular"
            aria-live="polite"
            style={{
              fontFamily: 'var(--font-mono)',
              fontWeight: 800,
              fontSize: 'clamp(2.8rem, 12vw, 3.8rem)',
              letterSpacing: '-0.02em',
              lineHeight: 1.05,
            }}
          >
            {fmt(remaining)}
          </div>

          <p style={{ margin: 0, fontSize: 13.5, color: 'var(--text-secondary)', maxWidth: 290 }}>
            {QUOTES[quoteIdx]}
          </p>

          <div style={{ display: 'flex', gap: 10, width: '100%', marginTop: 8 }}>
            <TactileButton
              variant={isRunning ? 'soft' : 'primary'}
              fullWidth
              haptic="medium"
              onClick={() => {
                if (isRunning) {
                  endEpochRef.current = null;
                  setIsRunning(false);
                } else {
                  endEpochRef.current = Date.now() + remaining * 1000;
                  setIsRunning(true);
                }
              }}
            >
              {isRunning ? <Pause size={18} /> : <Play size={18} />}
              {isRunning ? 'Pause' : 'Start Focus'}
            </TactileButton>
            <TactileButton
              variant="soft"
              ariaLabel="Reset timer"
              onClick={() => {
                setIsRunning(false);
                endEpochRef.current = null;
                setRemaining(minutes * 60);
              }}
              style={{ width: 52, padding: 0, flexShrink: 0 }}
            >
              <RotateCcw size={18} />
            </TactileButton>
          </div>

          {canCompleteEarly && (
            <TactileButton
              variant="success"
              fullWidth
              haptic="confirm"
              onClick={() => {
                setIsRunning(false);
                endEpochRef.current = null;
                sendToNative({
                  type: 'FOCUS_COMPLETE',
                  payload: { taskId: selectedTaskId, durationMinutes: minutes },
                });
                setRemaining(minutes * 60);
              }}
            >
              <Check size={17} />
              Complete Session
            </TactileButton>
          )}
        </TouchTiltCard>

        <TouchTiltCard style={{ padding: 16 }}>
          <span className="field-label">Duration Presets</span>
          <div className="chip-wrap">
            {PRESETS.map((m) => (
              <button
                key={m}
                type="button"
                className="glass-chip num-tabular"
                data-selected={minutes === m}
                disabled={isRunning}
                onClick={() => pickMinutes(m)}
              >
                {m} min
              </button>
            ))}
            <button
              type="button"
              className="glass-chip"
              data-selected={!PRESETS.includes(minutes)}
              disabled={isRunning}
              onClick={() => setShowCustom(true)}
            >
              Custom
            </button>
          </div>
        </TouchTiltCard>

        {activeTasks.length > 0 && (
          <TouchTiltCard style={{ padding: 16 }}>
            <label className="field-label" htmlFor="focus-task-select">
              Link to Task (optional)
            </label>
            <select
              id="focus-task-select"
              className="glass-select"
              disabled={isRunning}
              value={selectedTaskId ?? ''}
              onChange={(e) => setSelectedTaskId(e.target.value ? Number(e.target.value) : null)}
            >
              <option value="">Free focus session</option>
              {activeTasks.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.title} ({t.startTime})
                </option>
              ))}
            </select>
          </TouchTiltCard>
        )}
      </div>

      {showCustom && (
        <DialogModal title="Custom Duration" onClose={() => setShowCustom(false)}>
          <div className="chip-wrap" style={{ marginBottom: 14 }}>
            {CUSTOM_QUICK.map((m) => (
              <button
                key={m}
                type="button"
                className="glass-chip num-tabular"
                onClick={() => setCustomInput(String(m))}
              >
                {m}m
              </button>
            ))}
          </div>
          <label className="field-label" htmlFor="custom-focus-min">Minutes (1 – 720)</label>
          <input
            id="custom-focus-min"
            className="glass-input num-tabular"
            type="number"
            inputMode="numeric"
            min={1}
            max={720}
            value={customInput}
            onChange={(e) => setCustomInput(e.target.value)}
          />
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end', marginTop: 18 }}>
            <TactileButton variant="soft" onClick={() => setShowCustom(false)}>Cancel</TactileButton>
            <TactileButton
              variant="primary"
              onClick={() => {
                const parsed = Math.max(1, Math.min(720, Math.round(Number(customInput) || 25)));
                pickMinutes(parsed);
                setShowCustom(false);
              }}
            >
              Apply
            </TactileButton>
          </div>
        </DialogModal>
      )}
    </main>
  );
};
