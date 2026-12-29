import React, { useState } from 'react';
import {
  ArrowRight,
  BellRing,
  CalendarDays,
  Check,
  Rocket,
  ShieldCheck,
  Wallet,
} from 'lucide-react';
import type { AppSnapshot } from '../bridge/types';
import { sendToNative, triggerHaptic } from '../bridge/client';
import { TactileButton } from '../components/TactileButton';
import { Sheet } from '../components/Overlays';
import { TouchTiltCard } from '../components/TouchTiltCard';
import { FlowraaLogo } from '../components/BrandLogos';

const PAGES = [
  {
    icon: <CalendarDays size={44} />,
    title: 'Plan your day',
    subtitle: 'Build a daily and weekly timetable so important sessions never slip past you.',
    tint: 'var(--accent)',
    soft: 'var(--accent-soft)',
  },
  {
    icon: <BellRing size={44} />,
    title: 'Reminders even on silent',
    subtitle: 'High-priority alerts and optional pre-alerts keep every study block on schedule.',
    tint: 'var(--tone-info)',
    soft: 'var(--tone-info-soft)',
  },
  {
    icon: <Wallet size={44} />,
    title: 'Track where money goes',
    subtitle: 'Log daily expenses offline, compare spending trends, and stay inside your budget.',
    tint: 'var(--tone-success)',
    soft: 'var(--tone-success-soft)',
  },
];

const ROLES = ['Student', 'Working Professional', 'Other'];

export const OnboardingScreen: React.FC<{ snapshot: AppSnapshot; onDone: () => void }> = ({
  snapshot,
  onDone,
}) => {
  const [page, setPage] = useState(0);
  const [showSetup, setShowSetup] = useState(false);
  const [userName, setUserName] = useState(snapshot.userName || '');
  const [role, setRole] = useState(snapshot.userRole || 'Student');
  const [currencyCode, setCurrencyCode] = useState(snapshot.currencyCode || 'INR');
  const [budget, setBudget] = useState(
    snapshot.monthlyBudget > 0 ? String(Math.round(snapshot.monthlyBudget)) : '',
  );

  const current = PAGES[page];
  const isLast = page === PAGES.length - 1;
  const selectedCurrency =
    snapshot.constants.currencies.find((c) => c.code === currencyCode) ??
    snapshot.constants.currencies[0] ?? { code: 'INR', symbol: '₹' };

  const complete = () => {
    triggerHaptic('confirm');
    const parsedBudget = Number(budget.trim());
    sendToNative({
      type: 'ONBOARDING_COMPLETE',
      payload: {
        userName: userName.trim(),
        role,
        currencyCode,
        monthlyBudget: Number.isFinite(parsedBudget) && parsedBudget > 0 ? parsedBudget : null,
      },
    });
    setShowSetup(false);
    onDone();
  };

  return (
    <main className="screen-scroll screen-scroll-no-nav screen-stage">
      <div
        className="screen-container"
        style={{
          minHeight: 'calc(100svh - var(--inset-top) - var(--inset-bottom) - 56px)',
          justifyContent: 'space-between',
        }}
      >
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <FlowraaLogo size={34} radius={10} />
            <span
              className="status-pill"
              style={{
                background: 'var(--tone-success-soft)',
                color: 'var(--tone-success)',
                borderColor: 'color-mix(in srgb, var(--tone-success) 28%, transparent)',
              }}
            >
              <ShieldCheck size={13} />
              100% Offline
            </span>
          </div>
          <TactileButton variant="ghost" onClick={() => setShowSetup(true)}>
            Skip
          </TactileButton>
        </div>

        <TouchTiltCard
          className="glass-card-hero"
          style={{
            padding: '40px 26px',
            textAlign: 'center',
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            gap: 18,
          }}
        >
          <div
            className="icon-well"
            style={{
              width: 108,
              height: 108,
              borderRadius: 30,
              background: current.soft,
              color: current.tint,
            }}
          >
            {current.icon}
          </div>
          <h1
            style={{
              margin: 0,
              fontFamily: 'var(--font-heading)',
              fontWeight: 800,
              fontSize: 'clamp(1.5rem, 6vw, 2rem)',
              letterSpacing: '-0.03em',
              color: 'var(--text-primary)',
            }}
          >
            {current.title}
          </h1>
          <p style={{ margin: 0, fontSize: 15, color: 'var(--text-secondary)', maxWidth: 320 }}>
            {current.subtitle}
          </p>
        </TouchTiltCard>

        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 16 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            {PAGES.map((_, idx) => (
              <button
                key={idx}
                type="button"
                aria-label={`Go to page ${idx + 1}`}
                onClick={() => setPage(idx)}
                style={{
                  border: 0,
                  padding: 0,
                  width: idx === page ? 28 : 10,
                  height: 10,
                  borderRadius: 999,
                  background: idx === page ? 'var(--accent)' : 'var(--border-strong)',
                  transition: 'width 240ms var(--ease-spring), background 200ms var(--ease-out)',
                  cursor: 'pointer',
                }}
              />
            ))}
          </div>

          <TactileButton
            variant="primary"
            haptic="medium"
            onClick={() => {
              if (isLast) setShowSetup(true);
              else setPage((p) => p + 1);
            }}
          >
            {isLast ? (
              <>
                <Check size={17} />
                Set up
              </>
            ) : (
              <>
                Next
                <ArrowRight size={17} />
              </>
            )}
          </TactileButton>
        </div>
      </div>

      {showSetup && (
        <Sheet title="Quick Setup" onClose={() => setShowSetup(false)}>
          <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
            <p style={{ margin: 0, fontSize: 13.5, color: 'var(--text-secondary)' }}>
              Set your preferences. You can change these anytime in Settings.
            </p>

            <div>
              <label className="field-label" htmlFor="onb-name">
                Your Name (optional)
              </label>
              <input
                id="onb-name"
                className="glass-input"
                type="text"
                value={userName}
                onChange={(e) => setUserName(e.target.value)}
                placeholder="e.g. Jay"
                autoComplete="given-name"
              />
            </div>

            <div>
              <span className="field-label">I am a</span>
              <div className="chip-wrap">
                {ROLES.map((r) => (
                  <button
                    key={r}
                    type="button"
                    className="glass-chip"
                    data-selected={role === r}
                    onClick={() => {
                      triggerHaptic('tick');
                      setRole(r);
                    }}
                  >
                    {r}
                  </button>
                ))}
              </div>
            </div>

            <div>
              <label className="field-label" htmlFor="onb-currency">
                Currency
              </label>
              <select
                id="onb-currency"
                className="glass-select"
                value={currencyCode}
                onChange={(e) => setCurrencyCode(e.target.value)}
              >
                {snapshot.constants.currencies.map((c) => (
                  <option key={c.code} value={c.code}>
                    {c.symbol} {c.code}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="field-label" htmlFor="onb-budget">
                Monthly Budget (optional, {selectedCurrency.symbol})
              </label>
              <input
                id="onb-budget"
                className="glass-input num-tabular"
                type="number"
                inputMode="decimal"
                value={budget}
                onChange={(e) => setBudget(e.target.value)}
                placeholder="e.g. 5000"
              />
            </div>

            <TactileButton variant="primary" fullWidth haptic="confirm" onClick={complete}>
              <Rocket size={17} />
              Get Started
            </TactileButton>
          </div>
        </Sheet>
      )}
    </main>
  );
};
