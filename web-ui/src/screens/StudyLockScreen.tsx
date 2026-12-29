import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  BatteryCharging,
  Bell,
  ChevronDown,
  ChevronUp,
  Clock,
  Eye,
  History,
  Layers,
  Lock,
  Play,
  Plus,
  RefreshCw,
  RotateCcw,
  Search,
  Settings2,
  Shield,
  ShieldAlert,
  ShieldCheck,
  Trash2,
  X,
} from 'lucide-react';
import type { AppSnapshot, SystemSettingsTarget } from '../bridge/types';
import { sendToNative, triggerHaptic } from '../bridge/client';
import { TouchTiltCard } from '../components/TouchTiltCard';
import { TactileButton } from '../components/TactileButton';
import { Switch3D } from '../components/Switch3D';
import { Scene3DStage } from '../components/Scene3DStage';
import { DialogModal, Sheet } from '../components/Overlays';
import { AppBrandIcon } from '../components/BrandLogos';

const DURATION_PRESETS = [15, 25, 45, 60, 90, 120];

function fmtCountdown(sec: number): string {
  const s = Math.max(0, Math.floor(sec));
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const r = s % 60;
  const pad = (n: number) => String(n).padStart(2, '0');
  return h > 0 ? `${pad(h)}:${pad(m)}:${pad(r)}` : `${pad(m)}:${pad(r)}`;
}

export const StudyLockScreen: React.FC<{
  snapshot: AppSnapshot;
  isPaused: boolean;
  onBack: () => void;
}> = ({ snapshot, isPaused, onBack }) => {
  const [tab, setTab] = useState<'status' | 'blocked' | 'history'>('status');
  const [search, setSearch] = useState('');
  const [showStartSheet, setShowStartSheet] = useState(false);
  const [showAddSheet, setShowAddSheet] = useState(false);
  const [addSearch, setAddSearch] = useState('');
  const [sessionTitle, setSessionTitle] = useState('Deep Study Session');
  const [sessionMins, setSessionMins] = useState(25);
  const [customHours, setCustomHours] = useState('0');
  const [customMins, setCustomMins] = useState('35');
  const [useCustom, setUseCustom] = useState(false);
  const [showEndConfirm, setShowEndConfirm] = useState(false);
  const [showUsageDisclosure, setShowUsageDisclosure] = useState(false);
  const [showPermsRequired, setShowPermsRequired] = useState(false);
  const [expandedId, setExpandedId] = useState<number | null>(null);

  const lock = snapshot.studyLock;
  const perms = snapshot.permissions;
  const isFullBlocker = perms.usageAccess && perms.overlay;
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

  const filteredBlocked = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return lock.blockedApps;
    return lock.blockedApps.filter(
      (a) => a.appName.toLowerCase().includes(q) || a.packageName.toLowerCase().includes(q),
    );
  }, [lock.blockedApps, search]);

  const blockedPkgSet = useMemo(
    () => new Set(lock.blockedApps.map((b) => b.packageName)),
    [lock.blockedApps],
  );

  const filteredInstalled = useMemo(() => {
    const q = addSearch.trim().toLowerCase();
    return lock.installedApps.filter(
      (a) =>
        !blockedPkgSet.has(a.packageName) &&
        (!q || a.appName.toLowerCase().includes(q) || a.packageName.toLowerCase().includes(q)),
    );
  }, [lock.installedApps, blockedPkgSet, addSearch]);

  const tabIdx = tab === 'status' ? 0 : tab === 'blocked' ? 1 : 2;
  const activeCount = lock.blockedApps.filter((a) => a.isBlocked).length;

  const permRows: Array<{
    key: SystemSettingsTarget;
    label: string;
    desc: string;
    granted: boolean;
    icon: React.ReactNode;
    onEnable: () => void;
  }> = [
    {
      key: 'notification',
      label: 'Notifications',
      desc: 'Session start alerts & live countdown',
      granted: perms.notification,
      icon: <Bell size={18} />,
      onEnable: () => sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'notification' } }),
    },
    {
      key: 'exactAlarm',
      label: 'Exact Alarms',
      desc: 'Triggers reminders at the exact minute',
      granted: perms.exactAlarm,
      icon: <Clock size={18} />,
      onEnable: () => sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'exactAlarm' } }),
    },
    {
      key: 'usageAccess',
      label: 'Usage Access',
      desc: 'Detects which app is open during Study Lock',
      granted: perms.usageAccess,
      icon: <Eye size={18} />,
      onEnable: () => setShowUsageDisclosure(true),
    },
    {
      key: 'overlay',
      label: 'Display Over Other Apps',
      desc: 'Shows the focus shield over blocked apps',
      granted: perms.overlay,
      icon: <Layers size={18} />,
      onEnable: () => sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'overlay' } }),
    },
    {
      key: 'batteryOptimization',
      label: 'Battery Exemption',
      desc: 'Keeps distraction blocking alive in background',
      granted: perms.batteryOptimization,
      icon: <BatteryCharging size={18} />,
      onEnable: () => sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'batteryOptimization' } }),
    },
  ];

  const handleStart = () => {
    const mins = useCustom
      ? Math.max(1, Math.min(720, (Number(customHours) || 0) * 60 + (Number(customMins) || 0)))
      : sessionMins;
    sendToNative({
      type: 'LOCK_START',
      payload: { title: sessionTitle.trim() || 'Study Session', durationMinutes: mins },
    });
    setShowStartSheet(false);
    setTab('status');
  };

  return (
    <main className="screen-scroll screen-scroll-no-nav screen-stage">
      <div className="screen-container">
        <div className="sub-topbar">
          <button type="button" className="icon-btn" onClick={onBack} aria-label="Back">
            <ArrowLeft size={20} />
          </button>
          <h1 className="sub-topbar-title">Study Lock</h1>
          <button
            type="button"
            className="icon-btn"
            aria-label="Refresh Study Lock status"
            onClick={() => {
              triggerHaptic('tick');
              sendToNative({ type: 'REFRESH_ALL', payload: {} });
            }}
          >
            <RefreshCw size={18} />
          </button>
        </div>

        <div className="segmented" style={{ gridTemplateColumns: 'repeat(3, minmax(0, 1fr))' }}>
          <div
            className="segmented-thumb"
            style={{ width: 'calc((100% - 8px) / 3)', transform: `translate3d(${tabIdx * 100}%, 0, 0)` }}
          />
          {[
            { id: 'status' as const, label: 'Status' },
            { id: 'blocked' as const, label: 'Blocked' },
            { id: 'history' as const, label: 'History' },
          ].map((t) => (
            <button
              key={t.id}
              type="button"
              className="segmented-btn"
              data-active={tab === t.id}
              onClick={() => {
                triggerHaptic('tick');
                setTab(t.id);
              }}
            >
              {t.label}
            </button>
          ))}
        </div>

        {tab === 'status' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            {/* Sculpted 3D Shield Card + inline Start CTA (no overlapping FAB!) */}
            <TouchTiltCard className="glass-card-hero" style={{ padding: 18 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <Scene3DStage
                  kind="shield"
                  size={70}
                  accentHex={accentHex}
                  secondaryHex={secondaryHex}
                  active={lock.isActive}
                  paused={isPaused}
                  isDark={snapshot.isDark}
                  reduceMotion={reduceMotion}
                  lowEndTier={lowEndTier}
                />
                <div style={{ flex: 1, minWidth: 0 }}>
                  <div style={{ fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 16, whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>
                    Study Lock Shield
                  </div>
                  <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 2 }}>
                    {!lock.masterEnabled
                      ? 'Paused'
                      : isFullBlocker
                        ? 'Blocking ready'
                        : 'Setup needed'}
                  </div>
                </div>
                <Switch3D
                  checked={lock.masterEnabled}
                  ariaLabel="Toggle Study Lock master switch"
                  onChange={(next) => sendToNative({ type: 'LOCK_SET_MASTER', payload: { enabled: next } })}
                />
              </div>

              {lock.isActive ? (
                <div
                  style={{
                    marginTop: 14,
                    padding: 14,
                    borderRadius: 16,
                    background: 'var(--bg-muted)',
                    border: '1px solid color-mix(in srgb, var(--tone-purple) 36%, transparent)',
                    textAlign: 'center',
                  }}
                >
                  <span
                    className="status-pill"
                    style={{ background: 'var(--tone-purple-soft)', color: 'var(--tone-purple)' }}
                  >
                    {isFullBlocker ? 'Blocking active' : 'Self-discipline mode'}
                  </span>
                  <div style={{ fontWeight: 700, fontSize: 15, marginTop: 8 }}>{lock.taskTitle}</div>
                  <div
                    className="num-tabular"
                    style={{ fontFamily: 'var(--font-mono)', fontSize: 38, fontWeight: 800, margin: '4px 0' }}
                  >
                    {fmtCountdown(lock.remainingSeconds)}
                  </div>
                  <div style={{ fontSize: 12.5, color: 'var(--tone-warning)', fontWeight: 700, marginBottom: 12 }}>
                    Blocked attempts: {lock.blockedAttempts}
                  </div>
                  <TactileButton
                    variant="danger"
                    fullWidth
                    haptic="reject"
                    onClick={() => setShowEndConfirm(true)}
                  >
                    End Session Early
                  </TactileButton>
                </div>
              ) : (
                <div style={{ marginTop: 14 }}>
                  <TactileButton
                    variant="primary"
                    fullWidth
                    haptic="confirm"
                    disabled={!lock.masterEnabled}
                    onClick={() => {
                      if (!isFullBlocker) {
                        setShowPermsRequired(true);
                      } else {
                        setShowStartSheet(true);
                      }
                    }}
                  >
                    <Play size={16} />
                    {isFullBlocker ? 'Start Study Lock' : 'Enable Blocking & Start'}
                  </TactileButton>
                </div>
              )}
            </TouchTiltCard>

            {/* Mode Summary */}
            <TouchTiltCard style={{ padding: 14 }}>
              <div style={{ display: 'flex', gap: 12, alignItems: 'flex-start' }}>
                <div
                  className="icon-well"
                  style={{
                    width: 40,
                    height: 40,
                    background: isFullBlocker ? 'var(--tone-success-soft)' : 'var(--tone-warning-soft)',
                    color: isFullBlocker ? 'var(--tone-success)' : 'var(--tone-warning)',
                  }}
                >
                  {isFullBlocker ? <ShieldCheck size={20} /> : <ShieldAlert size={20} />}
                </div>
                <div>
                  <div style={{ fontWeight: 700, fontSize: 14.5 }}>
                    {isFullBlocker ? 'Full distraction blocker mode' : 'Self-discipline timer mode'}
                  </div>
                  <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', marginTop: 2 }}>
                    {isFullBlocker
                      ? `Guarding ${activeCount} apps. 100% offline — never reads messages or passwords.`
                      : 'Grant Usage Access and Display Over Other Apps to actively block distracting apps.'}
                  </div>
                </div>
              </div>
            </TouchTiltCard>

            {/* Android 13-16 Restricted Settings guide (only shown if needed) */}
            {perms.restrictedLikely && !isFullBlocker && (
              <TouchTiltCard style={{ padding: 16 }}>
                <div style={{ fontWeight: 800, fontSize: 15, marginBottom: 6 }}>
                  Unlock restricted settings (Android 13–16)
                </div>
                <ol style={{ margin: '0 0 12px', paddingLeft: 18, fontSize: 12.5, color: 'var(--text-secondary)', display: 'flex', flexDirection: 'column', gap: 6 }}>
                  <li>Tap <strong>Enable</strong> on Usage Access or Display Over Other Apps once.</li>
                  <li>If Android shows &ldquo;App was denied access&rdquo;, tap Close.</li>
                  <li>Open App Info below, tap the 3-dot menu, choose <strong>Allow restricted settings</strong>, and confirm.</li>
                  <li>Return and turn on both permissions.</li>
                </ol>
                <TactileButton
                  variant="soft"
                  fullWidth
                  onClick={() => sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'appInfo' } })}
                >
                  <Settings2 size={16} />
                  Open App Info
                </TactileButton>
              </TouchTiltCard>
            )}

            {/* Permission Health */}
            <TouchTiltCard style={{ padding: 14 }}>
              <h2 style={{ margin: '0 0 10px', fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 16 }}>
                Permission Health
              </h2>
              <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                {permRows.map((p) => (
                  <div
                    key={p.key}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: 12,
                      padding: 10,
                      borderRadius: 14,
                      background: 'var(--bg-muted)',
                    }}
                  >
                    <div
                      className="icon-well"
                      style={{
                        width: 40,
                        height: 40,
                        background: p.granted ? 'var(--tone-success-soft)' : 'var(--tone-warning-soft)',
                        color: p.granted ? 'var(--tone-success)' : 'var(--tone-warning)',
                      }}
                    >
                      {p.icon}
                    </div>
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ fontSize: 13.5, fontWeight: 700 }}>{p.label}</div>
                      <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>{p.desc}</div>
                    </div>
                    {p.granted ? (
                      <span
                        className="status-pill"
                        style={{ background: 'var(--tone-success-soft)', color: 'var(--tone-success)' }}
                      >
                        Allowed
                      </span>
                    ) : (
                      <TactileButton
                        variant="soft"
                        onClick={p.onEnable}
                        style={{ minHeight: 40, padding: '0 12px', fontSize: 12.5 }}
                      >
                        Enable
                      </TactileButton>
                    )}
                  </div>
                ))}
              </div>
            </TouchTiltCard>
          </div>
        )}

        {tab === 'blocked' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <div style={{ position: 'relative' }}>
              <Search size={17} color="var(--text-muted)" style={{ position: 'absolute', left: 14, top: '50%', transform: 'translateY(-50%)', pointerEvents: 'none' }} />
              <input
                className="glass-input"
                type="search"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="Search blocked apps..."
                style={{ paddingLeft: 42, paddingRight: search ? 44 : 14 }}
              />
              {search && (
                <button
                  type="button"
                  aria-label="Clear search"
                  onClick={() => setSearch('')}
                  style={{ position: 'absolute', right: 6, top: '50%', transform: 'translateY(-50%)', width: 38, height: 38, border: 0, background: 'transparent', color: 'var(--text-secondary)', cursor: 'pointer' }}
                >
                  <X size={17} />
                </button>
              )}
            </div>

            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8, flexWrap: 'wrap' }}>
              <span className="status-pill" style={{ background: 'var(--accent-soft)', color: 'var(--accent)' }}>
                {activeCount} of {lock.blockedApps.length} blocked
              </span>
              <div style={{ display: 'flex', gap: 8 }}>
                <TactileButton
                  variant="soft"
                  onClick={() => sendToNative({ type: 'LOCK_RESET_DEFAULTS', payload: {} })}
                  style={{ minHeight: 42, padding: '0 12px', fontSize: 12.5 }}
                >
                  <RotateCcw size={14} /> Reset
                </TactileButton>
                <TactileButton
                  variant="primary"
                  onClick={() => {
                    setShowAddSheet(true);
                    sendToNative({ type: 'LOCK_LOAD_INSTALLED_APPS', payload: {} });
                  }}
                  style={{ minHeight: 42, padding: '0 14px', fontSize: 12.5 }}
                >
                  <Plus size={15} /> Add App
                </TactileButton>
              </div>
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 9 }}>
              {filteredBlocked.map((app) => (
                <TouchTiltCard key={app.id} style={{ padding: 12 }} disabled>
                  <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                    <AppBrandIcon
                      packageName={app.packageName}
                      appName={app.appName}
                      icon={app.icon}
                      size={40}
                    />
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ fontWeight: 700, fontSize: 14.5 }}>{app.appName}</div>
                      <div style={{ fontSize: 11.5, color: 'var(--text-muted)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                        {app.packageName}
                      </div>
                    </div>
                    <Switch3D
                      checked={app.isBlocked}
                      ariaLabel={`Block ${app.appName}`}
                      onChange={(next) =>
                        sendToNative({ type: 'LOCK_TOGGLE_APP', payload: { id: app.id, isBlocked: next } })
                      }
                    />
                    <button
                      type="button"
                      aria-label={`Remove ${app.appName}`}
                      onClick={() => sendToNative({ type: 'LOCK_REMOVE_APP', payload: { id: app.id } })}
                      style={{ width: 40, height: 40, border: 0, background: 'transparent', color: 'var(--tone-danger)', cursor: 'pointer', flexShrink: 0 }}
                    >
                      <Trash2 size={17} />
                    </button>
                  </div>
                </TouchTiltCard>
              ))}
            </div>
          </div>
        )}

        {tab === 'history' && (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {lock.history.length === 0 ? (
              <TouchTiltCard style={{ padding: 28, textAlign: 'center', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 10 }}>
                <div className="icon-well" style={{ width: 54, height: 54, background: 'var(--tone-purple-soft)', color: 'var(--tone-purple)' }}>
                  <History size={24} />
                </div>
                <div style={{ fontWeight: 800, fontSize: 16 }}>No lock sessions yet</div>
                <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                  Start a Study Lock session to track focus history and blocked attempts.
                </div>
              </TouchTiltCard>
            ) : (
              lock.history.map((s) => {
                const isOpen = expandedId === s.id;
                const badgeColor =
                  s.status === 'completed'
                    ? 'var(--tone-success)'
                    : s.status === 'active'
                      ? 'var(--tone-purple)'
                      : 'var(--tone-warning)';
                return (
                  <TouchTiltCard
                    key={s.id}
                    onClick={() => {
                      const next = isOpen ? null : s.id;
                      setExpandedId(next);
                      if (next && !s.attemptsLoaded) {
                        sendToNative({ type: 'LOCK_LOAD_ATTEMPTS', payload: { sessionId: s.id } });
                      }
                    }}
                    style={{ padding: 14 }}
                  >
                    <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                      <div className="icon-well" style={{ width: 40, height: 40, background: 'var(--bg-muted)', color: badgeColor }}>
                        {s.status === 'active' ? <Lock size={18} /> : <Shield size={18} />}
                      </div>
                      <div style={{ flex: 1, minWidth: 0 }}>
                        <div style={{ fontWeight: 700, fontSize: 14.5 }}>{s.taskTitle}</div>
                        <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>
                          {s.startTime}, {s.actualMinutes}/{s.plannedMinutes} min
                        </div>
                      </div>
                      <span className="status-pill" style={{ background: 'var(--bg-muted)', color: badgeColor }}>
                        {s.blockedAttemptsCount} blocked
                      </span>
                      {isOpen ? <ChevronUp size={17} /> : <ChevronDown size={17} />}
                    </div>
                    {isOpen && (
                      <div style={{ marginTop: 10, paddingTop: 10, borderTop: '1px solid var(--border-subtle)', fontSize: 12.5, color: 'var(--text-secondary)' }}>
                        {s.attempts.length === 0 ? (
                          <div>No distraction attempts recorded for this session.</div>
                        ) : (
                          <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                            {s.attempts.map((a) => (
                              <div key={a.id} style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                                <AppBrandIcon
                                  packageName={a.packageName}
                                  appName={a.appName}
                                  icon={a.icon}
                                  size={26}
                                />
                                <span style={{ flex: 1, minWidth: 0, fontWeight: 600, color: 'var(--text-primary)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{a.appName}</span>
                                <span style={{ flexShrink: 0 }}>{a.timestamp}</span>
                              </div>
                            ))}
                          </div>
                        )}
                      </div>
                    )}
                  </TouchTiltCard>
                );
              })
            )}
          </div>
        )}
      </div>

      {showStartSheet && (
        <Sheet title="Start Study Lock" onClose={() => setShowStartSheet(false)}>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
            <div>
              <label className="field-label" htmlFor="sl-title">Session Label</label>
              <input
                id="sl-title"
                className="glass-input"
                type="text"
                value={sessionTitle}
                onChange={(e) => setSessionTitle(e.target.value)}
                placeholder="e.g. Exam Prep"
              />
            </div>

            <div>
              <span className="field-label">Duration</span>
              <div className="chip-wrap">
                {DURATION_PRESETS.map((m) => (
                  <button
                    key={m}
                    type="button"
                    className="glass-chip num-tabular"
                    data-selected={!useCustom && sessionMins === m}
                    onClick={() => {
                      setUseCustom(false);
                      setSessionMins(m);
                    }}
                  >
                    {m}m
                  </button>
                ))}
                <button
                  type="button"
                  className="glass-chip"
                  data-selected={useCustom}
                  onClick={() => setUseCustom(true)}
                >
                  Custom
                </button>
              </div>
              {useCustom && (
                <div className="two-col-grid" style={{ marginTop: 12 }}>
                  <div>
                    <label className="field-label" htmlFor="sl-hrs">Hours</label>
                    <input id="sl-hrs" className="glass-input num-tabular" type="number" min={0} max={12} value={customHours} onChange={(e) => setCustomHours(e.target.value)} />
                  </div>
                  <div>
                    <label className="field-label" htmlFor="sl-mins">Minutes</label>
                    <input id="sl-mins" className="glass-input num-tabular" type="number" min={0} max={59} value={customMins} onChange={(e) => setCustomMins(e.target.value)} />
                  </div>
                </div>
              )}
            </div>

            <TactileButton variant="primary" fullWidth haptic="confirm" onClick={handleStart}>
              <Lock size={16} />
              Lock {activeCount} Apps &amp; Start
            </TactileButton>
          </div>
        </Sheet>
      )}

      {showAddSheet && (
        <Sheet title="Add App to Block" onClose={() => setShowAddSheet(false)}>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
            <input
              className="glass-input"
              type="search"
              value={addSearch}
              onChange={(e) => setAddSearch(e.target.value)}
              placeholder="Search installed apps..."
            />
            {lock.isLoadingInstalledApps ? (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                {[0, 1, 2, 3].map((i) => (
                  <div key={i} className="shimmer" style={{ height: 56 }} />
                ))}
              </div>
            ) : filteredInstalled.length === 0 ? (
              <div style={{ padding: 20, textAlign: 'center', color: 'var(--text-secondary)', fontSize: 13.5 }}>
                No matching apps found.
              </div>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: 8, maxHeight: '52vh', overflowY: 'auto' }}>
                {filteredInstalled.map((app) => (
                  <div
                    key={app.packageName}
                    style={{
                      display: 'flex',
                      alignItems: 'center',
                      gap: 12,
                      padding: 10,
                      borderRadius: 14,
                      background: 'var(--bg-muted)',
                    }}
                  >
                    <AppBrandIcon
                      packageName={app.packageName}
                      appName={app.appName}
                      icon={app.icon}
                      size={40}
                    />
                    <div style={{ flex: 1, minWidth: 0 }}>
                      <div style={{ fontWeight: 700, fontSize: 14 }}>{app.appName}</div>
                      <div style={{ fontSize: 11, color: 'var(--text-muted)', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                        {app.packageName}
                      </div>
                    </div>
                    <TactileButton
                      variant="primary"
                      onClick={() => {
                        sendToNative({
                          type: 'LOCK_ADD_APP',
                          payload: { packageName: app.packageName, appName: app.appName },
                        });
                      }}
                      style={{ minHeight: 40, padding: '0 12px', fontSize: 12.5 }}
                    >
                      Add
                    </TactileButton>
                  </div>
                ))}
              </div>
            )}
          </div>
        </Sheet>
      )}

      {showPermsRequired && (
        <DialogModal title="Turn On App Blocking First" onClose={() => setShowPermsRequired(false)}>
          <p style={{ margin: '0 0 14px', fontSize: 13.5, color: 'var(--text-secondary)' }}>
            Android needs these permissions so Study Lock can actually block distracting apps when you open them:
          </p>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8, marginBottom: 14 }}>
            {!perms.usageAccess && (
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10, padding: 10, borderRadius: 12, background: 'var(--bg-muted)' }}>
                <span style={{ fontWeight: 700, fontSize: 13.5 }}>Usage Access</span>
                <TactileButton
                  variant="primary"
                  style={{ minHeight: 38, padding: '0 12px', fontSize: 12.5 }}
                  onClick={() => {
                    setShowPermsRequired(false);
                    setShowUsageDisclosure(true);
                  }}
                >
                  Enable
                </TactileButton>
              </div>
            )}
            {!perms.overlay && (
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 10, padding: 10, borderRadius: 12, background: 'var(--bg-muted)' }}>
                <span style={{ fontWeight: 700, fontSize: 13.5 }}>Display Over Other Apps</span>
                <TactileButton
                  variant="primary"
                  style={{ minHeight: 38, padding: '0 12px', fontSize: 12.5 }}
                  onClick={() => {
                    setShowPermsRequired(false);
                    sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'overlay' } });
                  }}
                >
                  Enable
                </TactileButton>
              </div>
            )}
            {perms.restrictedLikely && (
              <TactileButton
                variant="soft"
                fullWidth
                onClick={() => {
                  setShowPermsRequired(false);
                  sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'appInfo' } });
                }}
              >
                <Settings2 size={15} />
                Allow Restricted Settings (App Info)
              </TactileButton>
            )}
          </div>
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end', flexWrap: 'wrap' }}>
            <TactileButton variant="soft" onClick={() => setShowPermsRequired(false)}>Cancel</TactileButton>
            <TactileButton
              variant="ghost"
              onClick={() => {
                setShowPermsRequired(false);
                setShowStartSheet(true);
              }}
            >
              Timer Only
            </TactileButton>
          </div>
        </DialogModal>
      )}

      {showUsageDisclosure && (
        <DialogModal title="Usage Access Disclosure" onClose={() => setShowUsageDisclosure(false)}>
          <p style={{ margin: '0 0 18px', fontSize: 13.5, color: 'var(--text-secondary)' }}>
            Flowraa uses Android Usage Access only while a Study Lock session is active to detect if a blocked app opens in the foreground. All checks happen offline on your device. No browsing history, messages, or personal data ever leaves your phone.
          </p>
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
            <TactileButton variant="soft" onClick={() => setShowUsageDisclosure(false)}>Not now</TactileButton>
            <TactileButton
              variant="primary"
              onClick={() => {
                setShowUsageDisclosure(false);
                sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'usageAccess' } });
              }}
            >
              Continue
            </TactileButton>
          </div>
        </DialogModal>
      )}

      {showEndConfirm && (
        <DialogModal title="End Session Early?" onClose={() => setShowEndConfirm(false)}>
          <p style={{ margin: '0 0 18px', fontSize: 14, color: 'var(--text-secondary)' }}>
            Ending early will unlock your distracted apps right away.
          </p>
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
            <TactileButton variant="soft" onClick={() => setShowEndConfirm(false)}>Keep Focusing</TactileButton>
            <TactileButton
              variant="danger"
              haptic="reject"
              onClick={() => {
                setShowEndConfirm(false);
                sendToNative({ type: 'LOCK_END_EARLY', payload: {} });
              }}
            >
              End Early
            </TactileButton>
          </div>
        </DialogModal>
      )}
    </main>
  );
};
