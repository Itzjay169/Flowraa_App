import React, { useState } from 'react';
import {
  Bell,
  ChevronRight,
  Clock,
  Coins,
  Download,
  FileSpreadsheet,
  Palette,
  RefreshCw,
  Shield,
  ShieldCheck,
  Trash2,
  User,
  Wallet,
} from 'lucide-react';
import type { AppSnapshot, ThemeMode, ThemePresetKey } from '../bridge/types';
import { sendToNative, triggerHaptic } from '../bridge/client';
import { TouchTiltCard } from '../components/TouchTiltCard';
import { TactileButton } from '../components/TactileButton';
import { Switch3D } from '../components/Switch3D';
import { DialogModal } from '../components/Overlays';
import { FlowraaLogo, GitHubLogo, VexoraLogo } from '../components/BrandLogos';

const PRESETS: Array<{ key: ThemePresetKey; name: string; colorVar: string }> = [
  { key: 'indigo', name: 'Indigo', colorVar: 'var(--swatch-indigo)' },
  { key: 'neutral', name: 'Neutral', colorVar: 'var(--swatch-neutral)' },
  { key: 'matcha', name: 'Matcha', colorVar: 'var(--swatch-matcha)' },
  { key: 'stone', name: 'Stone', colorVar: 'var(--swatch-stone)' },
  { key: 'butter', name: 'Butter', colorVar: 'var(--swatch-butter)' },
];

const ROLES = ['Student', 'Working Professional', 'Other'];
const THEME_MODES: Array<{ key: ThemeMode; label: string }> = [
  { key: 'system', label: 'Follow System' },
  { key: 'light', label: 'Light' },
  { key: 'dark', label: 'Dark' },
];
const PRE_ALERT_OPTIONS = [5, 10, 15, 30];

export const SettingsScreen: React.FC<{
  snapshot: AppSnapshot;
  onOpenStudyLock: () => void;
  onOpenDonation: () => void;
}> = ({ snapshot, onOpenStudyLock, onOpenDonation }) => {
  const [dialog, setDialog] = useState<
    null | 'name' | 'role' | 'theme' | 'currency' | 'budget' | 'clear' | 'about'
  >(null);
  const [nameInput, setNameInput] = useState(snapshot.userName);
  const [budgetInput, setBudgetInput] = useState(
    snapshot.monthlyBudget > 0 ? String(Math.round(snapshot.monthlyBudget)) : '',
  );

  const updateSetting = (key: string, value: string | number | boolean) => {
    triggerHaptic('tick');
    sendToNative({ type: 'SETTING_UPDATE', payload: { key, value } });
  };

  return (
    <main className="screen-scroll screen-stage">
      <div className="screen-container">
        <header>
          <h1 style={{ margin: 0, fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: '1.65rem', letterSpacing: '-0.03em' }}>
            Settings
          </h1>
        </header>

        <SectionGroup title="Notifications">
          <SettingRow
            icon={<Bell size={18} />}
            title="Notification Permission"
            subtitle={snapshot.permissions.notification ? 'Task & Study Lock alerts' : 'Tap to allow'}
            status={snapshot.permissions.notification ? 'Allowed' : undefined}
            onClick={() => sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'notification' } })}
          />
          <SettingRow
            icon={<Clock size={18} />}
            title="Exact Alarms"
            subtitle={snapshot.permissions.exactAlarm ? 'Exact-minute reminders' : 'Tap to enable exact reminders'}
            status={snapshot.permissions.exactAlarm ? 'Allowed' : undefined}
            onClick={() => sendToNative({ type: 'OPEN_SYSTEM_SETTINGS', payload: { target: 'exactAlarm' } })}
          />
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, padding: '10px 4px' }}>
            <div className="icon-well" style={{ width: 40, height: 40, background: 'var(--accent-soft)', color: 'var(--accent)' }}>
              <Bell size={18} />
            </div>
            <div style={{ flex: 1, minWidth: 0 }}>
              <div style={{ fontWeight: 700, fontSize: 14.5 }}>Pre-Alert Reminder</div>
              <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                {snapshot.preAlertMinutes} minutes before start
              </div>
            </div>
            <Switch3D
              checked={snapshot.preAlertEnabled}
              ariaLabel="Toggle pre-alert reminder"
              onChange={(next) => updateSetting('preAlertEnabled', next)}
            />
          </div>
          {snapshot.preAlertEnabled && (
            <div className="chip-wrap" style={{ paddingLeft: 52 }}>
              {PRE_ALERT_OPTIONS.map((m) => (
                <button
                  key={m}
                  type="button"
                  className="glass-chip num-tabular"
                  data-selected={snapshot.preAlertMinutes === m}
                  onClick={() => updateSetting('preAlertMinutes', m)}
                >
                  {m} min
                </button>
              ))}
            </div>
          )}
        </SectionGroup>

        <SectionGroup title="Distraction Blocker">
          <SettingRow
            icon={<Shield size={18} />}
            title="Study Lock"
            subtitle={`${snapshot.studyLock.blockedAppsCount} apps configured`}
            tint="var(--tone-purple)"
            soft="var(--tone-purple-soft)"
            onClick={onOpenStudyLock}
          />
        </SectionGroup>

        <SectionGroup title="Profile">
          <SettingRow
            icon={<User size={18} />}
            title="Your Name"
            subtitle={snapshot.userName || 'Not set — tap to add'}
            onClick={() => {
              setNameInput(snapshot.userName);
              setDialog('name');
            }}
          />
          <SettingRow
            icon={<User size={18} />}
            title="Role"
            subtitle={snapshot.userRole}
            onClick={() => setDialog('role')}
          />
        </SectionGroup>

        <SectionGroup title="Appearance">
          <SettingRow
            icon={<Palette size={18} />}
            title="Theme Mode"
            subtitle={THEME_MODES.find((t) => t.key === snapshot.themeMode)?.label ?? 'Follow System'}
            onClick={() => setDialog('theme')}
          />
          <div style={{ paddingTop: 6 }}>
            <div style={{ fontSize: 12.5, fontWeight: 700, color: 'var(--text-secondary)', marginBottom: 8 }}>
              Astryx Theme Preset
            </div>
            <div className="chip-wrap">
              {PRESETS.map((p) => (
                <button
                  key={p.key}
                  type="button"
                  className="glass-chip"
                  data-selected={snapshot.preset === p.key}
                  onClick={() => updateSetting('preset', p.key)}
                >
                  <span
                    style={{
                      width: 12,
                      height: 12,
                      borderRadius: '50%',
                      background: p.colorVar,
                      display: 'inline-block',
                    }}
                  />
                  {p.name}
                </button>
              ))}
            </div>
          </div>
        </SectionGroup>

        <SectionGroup title="Budget & Currency">
          <SettingRow
            icon={<Coins size={18} />}
            title="Currency"
            subtitle={`${snapshot.currencySymbol} (${snapshot.currencyCode})`}
            onClick={() => setDialog('currency')}
          />
          <SettingRow
            icon={<Wallet size={18} />}
            title="Monthly Budget"
            subtitle={
              snapshot.monthlyBudget > 0
                ? `${snapshot.currencySymbol}${Math.round(snapshot.monthlyBudget).toLocaleString('en-IN')}`
                : 'Not set'
            }
            onClick={() => {
              setBudgetInput(snapshot.monthlyBudget > 0 ? String(Math.round(snapshot.monthlyBudget)) : '');
              setDialog('budget');
            }}
          />
        </SectionGroup>

        <SectionGroup title="Data">
          <SettingRow
            icon={<FileSpreadsheet size={18} />}
            title="Export Expenses as CSV"
            subtitle="Save via system file picker"
            onClick={() => sendToNative({ type: 'EXPORT_CSV', payload: {} })}
          />
          <SettingRow
            icon={<Trash2 size={18} />}
            title="Clear All Data"
            subtitle="Delete all tasks, expenses, and budgets"
            tint="var(--tone-danger)"
            soft="var(--tone-danger-soft)"
            onClick={() => setDialog('clear')}
          />
        </SectionGroup>

        <SectionGroup title="About">
          <SettingRow
            icon={snapshot.availableUpdate ? <Download size={18} /> : <RefreshCw size={18} />}
            title="Check for Updates"
            subtitle={
              snapshot.availableUpdate
                ? `v${snapshot.availableUpdate.version} available`
                : `Current: v${snapshot.device.versionName}`
            }
            onClick={() => sendToNative({ type: 'UPDATE_CHECK', payload: {} })}
          />
          <SettingRow
            icon={<VexoraLogo size={40} radius={12} />}
            rawIcon
            title="About the Developer"
            subtitle="Vexora Technology • Connect & support"
            onClick={onOpenDonation}
          />
          <SettingRow
            icon={<ShieldCheck size={18} />}
            title="Privacy Policy"
            subtitle="What stays on your phone"
            onClick={() =>
              sendToNative({ type: 'OPEN_URL', payload: { url: snapshot.constants.privacyPolicyUrl } })
            }
          />
          <SettingRow
            icon={<FlowraaLogo size={40} radius={12} />}
            rawIcon
            title="About Flowraa"
            subtitle={`Version ${snapshot.device.versionName}`}
            onClick={() => setDialog('about')}
          />
        </SectionGroup>
      </div>

      {dialog === 'name' && (
        <DialogModal title="Your Name" onClose={() => setDialog(null)}>
          <input
            className="glass-input"
            type="text"
            value={nameInput}
            onChange={(e) => setNameInput(e.target.value)}
            placeholder="e.g. Jay"
          />
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end', marginTop: 18 }}>
            <TactileButton variant="soft" onClick={() => setDialog(null)}>Cancel</TactileButton>
            <TactileButton
              variant="primary"
              onClick={() => {
                updateSetting('userName', nameInput.trim());
                setDialog(null);
              }}
            >
              Save
            </TactileButton>
          </div>
        </DialogModal>
      )}

      {dialog === 'role' && (
        <DialogModal title="Select Your Role" onClose={() => setDialog(null)}>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {ROLES.map((r) => (
              <TactileButton
                key={r}
                variant={snapshot.userRole === r ? 'primary' : 'soft'}
                fullWidth
                onClick={() => {
                  updateSetting('userRole', r);
                  setDialog(null);
                }}
              >
                {r}
              </TactileButton>
            ))}
          </div>
        </DialogModal>
      )}

      {dialog === 'theme' && (
        <DialogModal title="Choose Theme" onClose={() => setDialog(null)}>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {THEME_MODES.map((m) => (
              <TactileButton
                key={m.key}
                variant={snapshot.themeMode === m.key ? 'primary' : 'soft'}
                fullWidth
                onClick={() => {
                  updateSetting('themeMode', m.key);
                  setDialog(null);
                }}
              >
                {m.label}
              </TactileButton>
            ))}
          </div>
        </DialogModal>
      )}

      {dialog === 'currency' && (
        <DialogModal title="Select Currency" onClose={() => setDialog(null)}>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            {snapshot.constants.currencies.map((c) => (
              <TactileButton
                key={c.code}
                variant={snapshot.currencyCode === c.code ? 'primary' : 'soft'}
                fullWidth
                onClick={() => {
                  updateSetting('currency', c.code);
                  setDialog(null);
                }}
              >
                {c.symbol} {c.code}
              </TactileButton>
            ))}
          </div>
        </DialogModal>
      )}

      {dialog === 'budget' && (
        <DialogModal title="Set Monthly Budget" onClose={() => setDialog(null)}>
          <input
            className="glass-input num-tabular"
            type="number"
            inputMode="decimal"
            value={budgetInput}
            onChange={(e) => setBudgetInput(e.target.value)}
            placeholder="e.g. 5000"
          />
          <div style={{ display: 'flex', gap: 10, justifyContent: 'space-between', marginTop: 18 }}>
            <TactileButton
              variant="ghost"
              onClick={() => {
                updateSetting('monthlyBudget', 0);
                setDialog(null);
              }}
            >
              Remove
            </TactileButton>
            <div style={{ display: 'flex', gap: 8 }}>
              <TactileButton variant="soft" onClick={() => setDialog(null)}>Cancel</TactileButton>
              <TactileButton
                variant="primary"
                onClick={() => {
                  const val = Math.max(0, Number(budgetInput) || 0);
                  updateSetting('monthlyBudget', val);
                  setDialog(null);
                }}
              >
                Save
              </TactileButton>
            </div>
          </div>
        </DialogModal>
      )}

      {dialog === 'clear' && (
        <DialogModal title="Clear All Data?" onClose={() => setDialog(null)}>
          <p style={{ margin: '0 0 18px', fontSize: 13.5, color: 'var(--text-secondary)' }}>
            This permanently deletes all tasks, expenses, budgets, and session history.
          </p>
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
            <TactileButton variant="soft" onClick={() => setDialog(null)}>Cancel</TactileButton>
            <TactileButton
              variant="danger"
              haptic="reject"
              onClick={() => {
                sendToNative({ type: 'CLEAR_ALL_DATA', payload: {} });
                setDialog(null);
              }}
            >
              Clear All
            </TactileButton>
          </div>
        </DialogModal>
      )}

      {dialog === 'about' && (
        <DialogModal title="About Flowraa" onClose={() => setDialog(null)}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 12, marginBottom: 12 }}>
            <FlowraaLogo size={48} radius={14} />
            <div>
              <div style={{ fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 17 }}>Flowraa</div>
              <div style={{ fontSize: 12.5, color: 'var(--text-secondary)', fontWeight: 600 }}>
                Version {snapshot.device.versionName} (build {snapshot.device.versionCode})
              </div>
            </div>
          </div>
          <p style={{ margin: '0 0 12px', fontSize: 13.5, color: 'var(--text-secondary)' }}>
            {snapshot.constants.aboutFlowraa}
          </p>
          <p style={{ margin: '0 0 16px', fontSize: 12, color: 'var(--text-muted)' }}>
            {snapshot.constants.copyright}
          </p>
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
            <TactileButton
              variant="soft"
              onClick={() =>
                sendToNative({ type: 'OPEN_URL', payload: { url: snapshot.constants.githubProfileUrl } })
              }
            >
              <GitHubLogo size={16} /> GitHub
            </TactileButton>
            <TactileButton variant="primary" onClick={() => setDialog(null)}>Close</TactileButton>
          </div>
        </DialogModal>
      )}
    </main>
  );
};

const SectionGroup: React.FC<{ title: string; children: React.ReactNode }> = ({ title, children }) => (
  <TouchTiltCard style={{ padding: 14 }} disabled>
    <h2 style={{ margin: '0 0 8px', fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 15, color: 'var(--text-secondary)' }}>
      {title}
    </h2>
    <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>{children}</div>
  </TouchTiltCard>
);

const SettingRow: React.FC<{
  icon: React.ReactNode;
  rawIcon?: boolean;
  title: string;
  subtitle: string;
  status?: string;
  tint?: string;
  soft?: string;
  onClick: () => void;
}> = ({ icon, rawIcon = false, title, subtitle, status, tint = 'var(--accent)', soft = 'var(--accent-soft)', onClick }) => (
  <button
    type="button"
    onClick={onClick}
    style={{
      width: '100%',
      minHeight: 56,
      padding: '8px 4px',
      border: 0,
      borderRadius: 12,
      background: 'transparent',
      color: 'var(--text-primary)',
      display: 'flex',
      alignItems: 'center',
      gap: 12,
      textAlign: 'left',
      cursor: 'pointer',
    }}
  >
    {rawIcon ? (
      icon
    ) : (
      <div className="icon-well" style={{ width: 40, height: 40, background: soft, color: tint }}>
        {icon}
      </div>
    )}
    <div style={{ flex: 1, minWidth: 0 }}>
      <div style={{ fontWeight: 700, fontSize: 14.5 }}>{title}</div>
      <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>{subtitle}</div>
    </div>
    {status ? (
      <span className="status-pill" style={{ background: 'var(--tone-success-soft)', color: 'var(--tone-success)' }}>
        {status}
      </span>
    ) : (
      <ChevronRight size={18} color="var(--text-muted)" />
    )}
  </button>
);
