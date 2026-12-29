import React, { useEffect, useMemo, useRef, useState } from 'react';
import gsap from 'gsap';
import { useGSAP } from '@gsap/react';
import { Banner } from '@astryxdesign/core/Banner';
import {
  AlertTriangle,
  BellOff,
  CalendarClock,
  CalendarPlus,
  Check,
  CheckCircle2,
  ChevronRight,
  Clock,
  Download,
  Flame,
  Lock,
  PauseCircle,
  Play,
  Plus,
  RefreshCw,
  Shield,
  ShieldCheck,
  Sparkles,
  Timer,
  Wallet,
  Zap,
} from 'lucide-react';
import type { AppSnapshot, TaskItem } from '../bridge/types';
import { sendToNative, triggerHaptic } from '../bridge/client';
import { TouchTiltCard } from '../components/TouchTiltCard';
import { TactileButton } from '../components/TactileButton';
import { FocusRing3D } from '../components/FocusRing3D';
import { Scene3DStage } from '../components/Scene3DStage';
import { SplitRevealText } from '../components/SplitRevealText';
import { HomeShimmer } from '../components/Shimmer';

gsap.registerPlugin(useGSAP);

interface HomeScreenProps {
  snapshot: AppSnapshot;
  isPaused: boolean;
  onAddTask: () => void;
  onEditTask: (task: TaskItem) => void;
  onAddExpense: () => void;
  onOpenFocus: (taskId: number | null) => void;
  onOpenStudyLock: () => void;
}

function readToken(name: string, fallback: string): string {
  return getComputedStyle(document.documentElement).getPropertyValue(name).trim() || fallback;
}

function formatMMSS(totalSec: number): string {
  const s = Math.max(0, Math.floor(totalSec));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const r = s % 60;
  const pad = (n: number) => String(n).padStart(2, '0');
  return h > 0 ? `${pad(h)}:${pad(m)}:${pad(r)}` : `${pad(m)}:${pad(r)}`;
}

function useAnimatedNumber(target: number, disabled: boolean): number {
  const [val, setVal] = useState(target);
  const ref = useRef({ n: target });
  useEffect(() => {
    if (disabled) {
      setVal(target);
      ref.current.n = target;
      return;
    }
    const tw = gsap.to(ref.current, {
      n: target,
      duration: 0.65,
      ease: 'power3.out',
      onUpdate: () => setVal(ref.current.n),
    });
    return () => {
      tw.kill();
    };
  }, [target, disabled]);
  return val;
}

export const HomeScreen: React.FC<HomeScreenProps> = ({
  snapshot,
  isPaused,
  onAddTask,
  onEditTask,
  onAddExpense,
  onOpenFocus,
  onOpenStudyLock,
}) => {
  const rootRef = useRef<HTMLDivElement>(null);
  const orbRef = useRef<HTMLDivElement>(null);
  const [pullDist, setPullDist] = useState(0);
  const pullStartY = useRef<number | null>(null);

  const reduceMotion =
    snapshot.device.reduceMotion ||
    snapshot.device.batterySaver ||
    window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const lowEndTier = snapshot.device.lowEndTier || snapshot.device.batterySaver;

  const orbColors = useMemo(
    () => ({
      primary: readToken('--accent', 'rebeccapurple'),
      secondary: readToken('--orb-secondary', 'white'),
    }),
    [snapshot.preset, snapshot.isDark],
  );

  useEffect(() => {
    const onScroll = () => {
      if (orbRef.current && !reduceMotion) {
        orbRef.current.style.transform = `translate3d(0, ${Math.min(22, window.scrollY * 0.14)}px, 0)`;
      }
    };
    window.addEventListener('scroll', onScroll, { passive: true });
    return () => window.removeEventListener('scroll', onScroll);
  }, [reduceMotion]);

  useGSAP(
    () => {
      if (reduceMotion) return;
      gsap.from('.stagger-in', {
        y: 16,
        opacity: 0,
        duration: 0.44,
        stagger: 0.05,
        ease: 'power3.out',
        clearProps: 'transform,opacity',
      });
    },
    { scope: rootRef, dependencies: [reduceMotion] },
  );

  const animatedDone = Math.round(useAnimatedNumber(snapshot.todayStats.completed, reduceMotion));
  const animatedSpent = useAnimatedNumber(snapshot.expenseStats.todayTotal, reduceMotion);
  const spentDisplay =
    snapshot.expenseStats.todayTotal === 0
      ? snapshot.expenseStats.todayFormatted
      : `${snapshot.currencySymbol}${Math.round(animatedSpent).toLocaleString('en-IN')}`;

  if (snapshot.isLoading && snapshot.todayTasks.length === 0) {
    return (
      <main className="screen-scroll">
        <HomeShimmer />
      </main>
    );
  }

  const { streak, studyLock, nextTask, todayStats, expenseStats, permissions, availableUpdate } =
    snapshot;
  const pct = todayStats.total > 0 ? Math.round(todayStats.completionRate * 100) : 0;

  return (
    <main
      ref={rootRef}
      className="screen-scroll"
      onTouchStart={(e) => {
        pullStartY.current = window.scrollY <= 2 ? (e.touches[0]?.clientY ?? null) : null;
      }}
      onTouchMove={(e) => {
        if (pullStartY.current === null) return;
        const dy = (e.touches[0]?.clientY ?? 0) - pullStartY.current;
        if (dy > 0 && window.scrollY <= 2) setPullDist(Math.min(72, dy * 0.45));
      }}
      onTouchEnd={() => {
        if (pullDist > 50 && !snapshot.isRefreshing) {
          triggerHaptic('medium');
          sendToNative({ type: 'REFRESH_ALL', payload: {} });
        }
        pullStartY.current = null;
        setPullDist(0);
      }}
      style={{
        background: `radial-gradient(ellipse 90% 42% at 20% 0%, color-mix(in srgb, var(--accent) ${
          snapshot.isDark ? '18%' : '14%'
        }, transparent), transparent 65%), var(--bg-body)`,
      }}
    >
      {(pullDist > 12 || snapshot.isRefreshing) && (
        <div
          aria-live="polite"
          style={{
            display: 'flex',
            justifyContent: 'center',
            marginBottom: 8,
            opacity: snapshot.isRefreshing ? 1 : Math.min(1, pullDist / 48),
          }}
        >
          <span
            className="status-pill"
            style={{ background: 'var(--bg-glass-strong)', color: 'var(--text-secondary)' }}
          >
            <RefreshCw
              size={13}
              style={{ animation: snapshot.isRefreshing ? 'spin 0.9s linear infinite' : undefined }}
            />
            {snapshot.isRefreshing ? 'Refreshing' : 'Release to refresh'}
          </span>
        </div>
      )}

      <div className="screen-container">
        <header
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 8,
          }}
        >
          <div style={{ flex: '1 1 auto', minWidth: 0 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 7, flexWrap: 'wrap' }}>
              <span style={{ fontSize: 12.5, fontWeight: 600, color: 'var(--text-secondary)' }}>
                {snapshot.dateLabel}
              </span>
              <span
                className="status-pill"
                style={{
                  background: 'var(--tone-success-soft)',
                  color: 'var(--tone-success)',
                  borderColor: 'color-mix(in srgb, var(--tone-success) 28%, transparent)',
                }}
              >
                Offline
              </span>
            </div>

            <SplitRevealText
              text={snapshot.greeting}
              as="h1"
              reduceMotion={reduceMotion}
              style={{
                fontFamily: 'var(--font-heading)',
                fontWeight: 800,
                fontSize: 'clamp(1.42rem, 5.5vw, 2.05rem)',
                lineHeight: 1.12,
                letterSpacing: '-0.03em',
                color: 'var(--text-primary)',
                overflowWrap: 'break-word',
                minWidth: 0,
              }}
            />

            <p style={{ margin: '5px 0 0', fontSize: 13, color: 'var(--text-secondary)', fontWeight: 500 }}>
              {streak.currentStreak > 0
                ? `${streak.currentStreak} day streak, ${streak.totalStudyHours.toFixed(1)}h focused`
                : 'Focus-ready today'}
            </p>
          </div>

          <div ref={orbRef} style={{ willChange: 'transform', flexShrink: 0 }}>
            <Scene3DStage
              kind="home"
              size={112}
              accentHex={orbColors.primary}
              secondaryHex={orbColors.secondary}
              progress={todayStats.completionRate}
              active={studyLock.isActive}
              paused={isPaused}
              isDark={snapshot.isDark}
              reduceMotion={reduceMotion}
              lowEndTier={lowEndTier}
            />
          </div>
        </header>

        {availableUpdate && (
          <div className="stagger-in">
            <Banner
              status="info"
              title={`Flowraa v${availableUpdate.version} available`}
              description={`Download (${availableUpdate.sizeMbLabel}) and install in place.`}
              endContent={
                <TactileButton
                  variant="primary"
                  onClick={() => sendToNative({ type: 'UPDATE_CHECK', payload: {} })}
                >
                  <Download size={15} />
                  Update
                </TactileButton>
              }
            />
          </div>
        )}

        {(!permissions.notification || !permissions.exactAlarm) && (
          <div className="stagger-in" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {!permissions.notification && (
              <Banner
                status="warning"
                title="Notifications are turned off"
                description="Allow notifications so Flowraa alerts you on time."
                endContent={
                  <TactileButton
                    variant="soft"
                    onClick={() =>
                      sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'notification' } })
                    }
                  >
                    <BellOff size={15} />
                    Enable
                  </TactileButton>
                }
              />
            )}
            {!permissions.exactAlarm && (
              <Banner
                status="warning"
                title="Exact alarms needed"
                description="Allow exact alarms so reminders fire at the right minute."
                endContent={
                  <TactileButton
                    variant="soft"
                    onClick={() =>
                      sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'exactAlarm' } })
                    }
                  >
                    <AlertTriangle size={15} />
                    Allow
                  </TactileButton>
                }
              />
            )}
          </div>
        )}

        <div className="home-grid">
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            {/* Next Task / Caught Up */}
            <div className="stagger-in">
              {nextTask ? (
                <TouchTiltCard className="glass-card-hero" style={{ padding: 18 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8 }}>
                    <span
                      className="status-pill"
                      style={{
                        background: nextTask.isRunning ? 'var(--tone-info-soft)' : 'var(--accent-soft)',
                        color: nextTask.isRunning ? 'var(--tone-info)' : 'var(--accent)',
                      }}
                    >
                      {nextTask.isRunning ? 'Live now' : 'Next up'}
                    </span>
                    <span className="num-tabular" style={{ fontSize: 12.5, fontWeight: 700, color: 'var(--accent)' }}>
                      {nextTask.countdown}
                    </span>
                  </div>
                  <div
                    style={{
                      marginTop: 12,
                      fontFamily: 'var(--font-heading)',
                      fontWeight: 800,
                      fontSize: 20,
                      letterSpacing: '-0.025em',
                    }}
                  >
                    {nextTask.title}
                  </div>
                  <div
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: 8,
                      marginTop: 6,
                      fontSize: 13,
                      color: 'var(--text-secondary)',
                      flexWrap: 'wrap',
                    }}
                  >
                    <Clock size={14} />
                    <span className="num-tabular">
                      {nextTask.startTime} – {nextTask.endTime}
                    </span>
                    {nextTask.subject && (
                      <span className="status-pill" style={{ background: 'var(--bg-muted)', color: 'var(--text-secondary)' }}>
                        {nextTask.subject}
                      </span>
                    )}
                  </div>
                  <div style={{ display: 'flex', gap: 10, marginTop: 16 }}>
                    {nextTask.isUpcoming && (
                      <TactileButton
                        variant="primary"
                        fullWidth
                        haptic="confirm"
                        onClick={() =>
                          sendToNative({ type: 'TASK_ACTION', payload: { action: 'start', taskId: nextTask.id } })
                        }
                      >
                        <Play size={16} />
                        Start Now
                      </TactileButton>
                    )}
                    {nextTask.isRunning && (
                      <TactileButton
                        variant="success"
                        fullWidth
                        haptic="confirm"
                        onClick={() =>
                          sendToNative({ type: 'TASK_ACTION', payload: { action: 'complete', taskId: nextTask.id } })
                        }
                      >
                        <Check size={17} />
                        Mark Complete
                      </TactileButton>
                    )}
                    <TactileButton
                      variant="soft"
                      ariaLabel="Focus on task"
                      onClick={() => onOpenFocus(nextTask.id)}
                      style={{ width: 52, padding: 0, flexShrink: 0 }}
                    >
                      <Timer size={19} />
                    </TactileButton>
                  </div>
                </TouchTiltCard>
              ) : (
                <TouchTiltCard className="glass-card-hero" style={{ padding: 18 }}>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
                    <div
                      className="icon-well"
                      style={{
                        width: 48,
                        height: 48,
                        background: 'var(--tone-success-soft)',
                        color: 'var(--tone-success)',
                      }}
                    >
                      <Sparkles size={22} />
                    </div>
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 17 }}>
                        All caught up
                      </div>
                      <div style={{ fontSize: 13, color: 'var(--text-secondary)', marginTop: 2 }}>
                        No upcoming tasks scheduled right now.
                      </div>
                    </div>
                  </div>
                </TouchTiltCard>
              )}
            </div>

            {/* Study Lock Shield Card */}
            <div className="stagger-in">
              <TouchTiltCard
                onClick={onOpenStudyLock}
                ariaLabel="Open Study Lock distraction shield"
                className={studyLock.isActive ? 'glass-card-hero' : ''}
                style={{ padding: 16 }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  <div
                    className="icon-well"
                    style={{
                      width: 46,
                      height: 46,
                      background: studyLock.isActive ? 'var(--tone-purple-soft)' : 'var(--accent-soft)',
                      color: studyLock.isActive ? 'var(--tone-purple)' : 'var(--accent)',
                    }}
                  >
                    {studyLock.isActive ? <Lock size={21} /> : <Shield size={21} />}
                  </div>
                  <div style={{ flex: 1, minWidth: 0 }}>
                    <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
                      <span style={{ fontFamily: 'var(--font-heading)', fontWeight: 700, fontSize: 15.5 }}>
                        {studyLock.isActive ? 'Study Lock Active' : 'Study Lock Shield'}
                      </span>
                      {studyLock.isActive && (
                        <span
                          className="status-pill"
                          style={{ background: 'var(--tone-purple-soft)', color: 'var(--tone-purple)' }}
                        >
                          Active
                        </span>
                      )}
                    </div>
                    <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 2 }}>
                      {studyLock.isActive
                        ? `Guarding ${studyLock.taskTitle}`
                        : 'Block distracting apps while studying'}
                    </div>
                  </div>
                  <ChevronRight size={18} color="var(--text-muted)" />
                </div>

                <div
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    gap: 8,
                    marginTop: 14,
                    paddingTop: 12,
                    borderTop: '1px solid var(--border-subtle)',
                  }}
                >
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                    <span
                      className="status-pill"
                      style={{
                        background: studyLock.masterEnabled ? 'var(--tone-success-soft)' : 'var(--bg-muted)',
                        color: studyLock.masterEnabled ? 'var(--tone-success)' : 'var(--text-secondary)',
                      }}
                    >
                      {studyLock.masterEnabled ? <ShieldCheck size={13} /> : <PauseCircle size={13} />}
                      {studyLock.masterEnabled ? 'Ready' : 'Paused'}
                    </span>
                    <span
                      className="status-pill"
                      style={{ background: 'var(--accent-soft)', color: 'var(--accent)' }}
                    >
                      {studyLock.blockedAppsCount} locked
                    </span>
                  </div>
                  {studyLock.isActive ? (
                    <span
                      className="num-tabular"
                      style={{ fontFamily: 'var(--font-mono)', fontWeight: 800, fontSize: 15, color: 'var(--tone-purple)' }}
                    >
                      {formatMMSS(studyLock.remainingSeconds)}
                    </span>
                  ) : (
                    <span style={{ fontSize: 12.5, fontWeight: 700, color: 'var(--accent)' }}>Manage</span>
                  )}
                </div>
              </TouchTiltCard>
            </div>

            {/* 4 Balanced Quick Actions */}
            <div
              className="stagger-in"
              style={{ display: 'grid', gridTemplateColumns: 'repeat(4, minmax(0, 1fr))', gap: 10 }}
            >
              {[
                { label: 'Add Task', icon: <CalendarPlus size={20} />, tint: 'var(--accent)', soft: 'var(--accent-soft)', action: onAddTask },
                { label: 'Focus', icon: <Timer size={20} />, tint: 'var(--tone-info)', soft: 'var(--tone-info-soft)', action: () => onOpenFocus(null) },
                { label: 'Lock', icon: <Shield size={20} />, tint: 'var(--tone-purple)', soft: 'var(--tone-purple-soft)', action: onOpenStudyLock },
                { label: 'Expense', icon: <Wallet size={20} />, tint: 'var(--tone-danger)', soft: 'var(--tone-danger-soft)', action: onAddExpense },
              ].map((q) => (
                <TouchTiltCard
                  key={q.label}
                  onClick={q.action}
                  ariaLabel={q.label}
                  maxTilt={7}
                  style={{
                    padding: '12px 6px',
                    minHeight: 86,
                    display: 'flex',
                    flexDirection: 'column',
                    alignItems: 'center',
                    justifyContent: 'center',
                    gap: 8,
                  }}
                >
                  <div className="icon-well" style={{ width: 38, height: 38, background: q.soft, color: q.tint }}>
                    {q.icon}
                  </div>
                  <span style={{ fontSize: 12, fontWeight: 700, textAlign: 'center', lineHeight: 1.15 }}>
                    {q.label}
                  </span>
                </TouchTiltCard>
              ))}
            </div>
          </div>

          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            {/* Streak Strip */}
            <div className="stagger-in">
              <TouchTiltCard style={{ padding: 14 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  <div
                    className="icon-well"
                    style={{
                      width: 42,
                      height: 42,
                      background: streak.currentStreak > 0 ? 'var(--tone-orange-soft)' : 'var(--accent-soft)',
                      color: streak.currentStreak > 0 ? 'var(--tone-orange)' : 'var(--accent)',
                    }}
                  >
                    {streak.currentStreak > 0 ? <Flame size={20} /> : <Zap size={20} />}
                  </div>
                  <div style={{ flex: 1, minWidth: 0 }}>
                    <div style={{ fontFamily: 'var(--font-heading)', fontWeight: 700, fontSize: 14.5 }}>
                      {streak.currentStreak > 0
                        ? `${streak.currentStreak} day study streak`
                        : 'Ignite your study streak'}
                    </div>
                    <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 1 }}>
                      {streak.currentStreak > 0
                        ? `Best ${streak.bestStreak} days, ${streak.totalStudyHours.toFixed(1)}h studied`
                        : 'Finish one task today to start your momentum'}
                    </div>
                  </div>
                  {streak.currentStreak > 0 && (
                    <span
                      className="status-pill num-tabular"
                      style={{ background: 'var(--tone-orange-soft)', color: 'var(--tone-orange)' }}
                    >
                      {Math.round(streak.totalStudyHours)}h
                    </span>
                  )}
                </div>
              </TouchTiltCard>
            </div>

            {/* Today Stats */}
            <div className="stagger-in two-col-grid">
              <TouchTiltCard style={{ padding: 16, display: 'flex', flexDirection: 'column', justifyContent: 'space-between', minHeight: 132 }}>
                <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                  <FocusRing3D progress={todayStats.completionRate} size={46} strokeWidth={4.5}>
                    <CheckCircle2 size={18} color="var(--tone-success)" />
                  </FocusRing3D>
                  {todayStats.total > 0 && (
                    <span className="num-tabular" style={{ fontSize: 12, fontWeight: 700, color: 'var(--tone-success)' }}>
                      {pct}%
                    </span>
                  )}
                </div>
                <div style={{ marginTop: 12 }}>
                  <div className="num-tabular" style={{ fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 24, lineHeight: 1.1 }}>
                    {animatedDone}/{todayStats.total}
                  </div>
                  <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 3 }}>Tasks Done</div>
                </div>
              </TouchTiltCard>

              <TouchTiltCard
                onClick={onAddExpense}
                ariaLabel="Log today's expense"
                style={{ padding: 16, display: 'flex', flexDirection: 'column', justifyContent: 'space-between', minHeight: 132 }}
              >
                <div className="icon-well" style={{ width: 44, height: 44, background: 'var(--tone-orange-soft)', color: 'var(--tone-orange)' }}>
                  <Wallet size={20} />
                </div>
                <div style={{ marginTop: 12 }}>
                  <div className="num-tabular" style={{ fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 24, lineHeight: 1.1 }}>
                    {spentDisplay}
                  </div>
                  <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 3 }}>Spent Today</div>
                  <div className="num-tabular" style={{ fontSize: 11.5, fontWeight: 700, color: 'var(--tone-orange)', marginTop: 2 }}>
                    Month: {expenseStats.monthFormatted}
                  </div>
                </div>
              </TouchTiltCard>
            </div>

            {/* Today's Schedule */}
            <section className="stagger-in" aria-label="Today's Schedule">
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 10 }}>
                <h2 style={{ margin: 0, fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 18, letterSpacing: '-0.02em' }}>
                  Today&apos;s Schedule
                </h2>
                {snapshot.todayTasks.length > 0 && (
                  <span style={{ fontSize: 12, fontWeight: 600, color: 'var(--text-muted)' }}>
                    {snapshot.todayTasks.length} planned
                  </span>
                )}
              </div>

              {snapshot.todayTasks.length === 0 ? (
                <TouchTiltCard
                  style={{
                    padding: '24px 20px',
                    textAlign: 'center',
                    display: 'flex',
                    flexDirection: 'column',
                    alignItems: 'center',
                    gap: 10,
                  }}
                >
                  <div className="icon-well" style={{ width: 54, height: 54, borderRadius: 18, background: 'var(--accent-soft)', color: 'var(--accent)' }}>
                    <CalendarClock size={25} />
                  </div>
                  <div style={{ fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 16.5 }}>
                    No tasks today
                  </div>
                  <div style={{ fontSize: 13, color: 'var(--text-secondary)', maxWidth: 260 }}>
                    Add your first study block to activate reminders and focus tracking.
                  </div>
                  <div style={{ marginTop: 4 }}>
                    <TactileButton variant="primary" onClick={onAddTask}>
                      <Plus size={17} />
                      Add Task
                    </TactileButton>
                  </div>
                </TouchTiltCard>
              ) : (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                  {snapshot.todayTasks.map((task) => {
                    const color = task.isCompleted
                      ? 'var(--tone-success)'
                      : task.isRunning
                        ? 'var(--tone-info)'
                        : task.isMissed
                          ? 'var(--tone-danger)'
                          : 'var(--accent)';
                    return (
                      <TouchTiltCard key={task.id} onClick={() => onEditTask(task)} style={{ padding: 14 }}>
                        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                          <div style={{ width: 4, alignSelf: 'stretch', minHeight: 40, borderRadius: 999, background: color, flexShrink: 0 }} />
                          <div style={{ flex: 1, minWidth: 0 }}>
                            <div
                              style={{
                                fontFamily: 'var(--font-heading)',
                                fontWeight: 700,
                                fontSize: 14.5,
                                color: task.isCompleted ? 'var(--text-muted)' : 'var(--text-primary)',
                                textDecoration: task.isCompleted ? 'line-through' : 'none',
                              }}
                            >
                              {task.title}
                            </div>
                            <div style={{ display: 'flex', gap: 8, marginTop: 3, fontSize: 12, color: 'var(--text-secondary)', flexWrap: 'wrap' }}>
                              <span className="num-tabular">{task.startTime} – {task.endTime}</span>
                              {task.subject && <span>{task.subject}</span>}
                              {task.enableStudyLock && (
                                <span style={{ display: 'inline-flex', alignItems: 'center', gap: 3, color: 'var(--tone-purple)', fontWeight: 600 }}>
                                  <Lock size={11} /> Lock
                                </span>
                              )}
                            </div>
                          </div>
                          <div style={{ display: 'flex', gap: 6 }} onClick={(e) => e.stopPropagation()}>
                            {task.isUpcoming && (
                              <TactileButton
                                variant="soft"
                                ariaLabel={`Start ${task.title}`}
                                onClick={() => sendToNative({ type: 'TASK_ACTION', payload: { action: 'start', taskId: task.id } })}
                                style={{ width: 48, minHeight: 48, padding: 0 }}
                              >
                                <Play size={16} />
                              </TactileButton>
                            )}
                            {task.isRunning && (
                              <TactileButton
                                variant="success"
                                haptic="confirm"
                                ariaLabel={`Complete ${task.title}`}
                                onClick={() => sendToNative({ type: 'TASK_ACTION', payload: { action: 'complete', taskId: task.id } })}
                                style={{ width: 48, minHeight: 48, padding: 0 }}
                              >
                                <Check size={17} />
                              </TactileButton>
                            )}
                            {!task.isCompleted && (
                              <TactileButton
                                variant="soft"
                                ariaLabel={`Focus on ${task.title}`}
                                onClick={() => onOpenFocus(task.id)}
                                style={{ width: 48, minHeight: 48, padding: 0 }}
                              >
                                <Timer size={16} />
                              </TactileButton>
                            )}
                          </div>
                        </div>
                      </TouchTiltCard>
                    );
                  })}
                </div>
              )}
            </section>
          </div>
        </div>
      </div>
    </main>
  );
};
