import React, { useState } from 'react';
import {
  CalendarCheck,
  Clock,
  Flame,
  PiggyBank,
  Tag,
  TrendingUp,
  Wallet,
  XCircle,
} from 'lucide-react';
import type { AppSnapshot } from '../bridge/types';
import { triggerHaptic } from '../bridge/client';
import { TouchTiltCard } from '../components/TouchTiltCard';
import { CategoryBars, DailyTrendChart, WeeklyBarChart } from '../components/Charts';

export const ReportsScreen: React.FC<{ snapshot: AppSnapshot }> = ({ snapshot }) => {
  const [tab, setTab] = useState<'schedule' | 'money'>('schedule');
  const r = snapshot.reports;
  const e = snapshot.expenseStats;
  const s = snapshot.streak;

  return (
    <main className="screen-scroll screen-stage">
      <div className="screen-container">
        <header>
          <h1 style={{ margin: 0, fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: '1.65rem', letterSpacing: '-0.03em' }}>
            Reports
          </h1>
        </header>

        <div className="segmented" style={{ gridTemplateColumns: 'repeat(2, minmax(0, 1fr))' }}>
          <div
            className="segmented-thumb"
            style={{ width: 'calc((100% - 8px) / 2)', transform: `translate3d(${tab === 'schedule' ? 0 : 100}%, 0, 0)` }}
          />
          <button
            type="button"
            className="segmented-btn"
            data-active={tab === 'schedule'}
            onClick={() => {
              triggerHaptic('tick');
              setTab('schedule');
            }}
          >
            Schedule
          </button>
          <button
            type="button"
            className="segmented-btn"
            data-active={tab === 'money'}
            onClick={() => {
              triggerHaptic('tick');
              setTab('money');
            }}
          >
            Money
          </button>
        </div>

        {tab === 'schedule' ? (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div className="two-col-grid">
              <MetricCard label="Planned" value={String(r.plannedMonth)} icon={<CalendarCheck size={18} />} tint="var(--accent)" soft="var(--accent-soft)" />
              <MetricCard label="Completed" value={String(r.completedMonth)} icon={<CalendarCheck size={18} />} tint="var(--tone-success)" soft="var(--tone-success-soft)" />
              <MetricCard label="Missed" value={String(r.missedMonth)} icon={<XCircle size={18} />} tint="var(--tone-danger)" soft="var(--tone-danger-soft)" />
              <MetricCard label="Completion Rate" value={`${r.monthCompletionRatePercent}%`} icon={<TrendingUp size={18} />} tint={r.monthCompletionRatePercent >= 70 ? 'var(--tone-success)' : 'var(--tone-warning)'} soft={r.monthCompletionRatePercent >= 70 ? 'var(--tone-success-soft)' : 'var(--tone-warning-soft)'} />
              <MetricCard label="Current Streak" value={`${s.currentStreak} Days`} sub={`Best: ${s.bestStreak} days`} icon={<Flame size={18} />} tint="var(--tone-orange)" soft="var(--tone-orange-soft)" />
              <MetricCard label="Study Hours" value={`${s.totalStudyHours.toFixed(1)} hrs`} icon={<Clock size={18} />} tint="var(--tone-info)" soft="var(--tone-info-soft)" />
            </div>

            <TouchTiltCard style={{ padding: 16 }}>
              <h2 style={{ margin: '0 0 6px', fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 16 }}>
                This Week&apos;s Completions
              </h2>
              <WeeklyBarChart labels={r.weekLabels} counts={r.weekCounts} />
            </TouchTiltCard>
          </div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            <div className="two-col-grid">
              <MetricCard label="Monthly Total" value={e.monthFormatted} icon={<Wallet size={18} />} tint="var(--tone-danger)" soft="var(--tone-danger-soft)" />
              <MetricCard label="Daily Average" value={e.dailyAverageFormatted} icon={<TrendingUp size={18} />} tint="var(--tone-orange)" soft="var(--tone-orange-soft)" />
              <MetricCard label="Top Category" value={e.topCategory} icon={<Tag size={18} />} tint="var(--accent)" soft="var(--accent-soft)" />
              <MetricCard
                label={r.hasBudget ? (r.overBudget ? 'Over Budget' : 'Budget Remaining') : 'Peak Day'}
                value={r.hasBudget ? r.budgetRemainingFormatted : e.mostExpensiveDay}
                icon={<PiggyBank size={18} />}
                tint={r.hasBudget ? (r.overBudget ? 'var(--tone-danger)' : 'var(--tone-success)') : 'var(--tone-info)'}
                soft={r.hasBudget ? (r.overBudget ? 'var(--tone-danger-soft)' : 'var(--tone-success-soft)') : 'var(--tone-info-soft)'}
              />
            </div>

            {r.spendingInsight && (
              <TouchTiltCard style={{ padding: 14 }}>
                <div style={{ fontSize: 13.5, color: 'var(--text-primary)', fontWeight: 600 }}>
                  {r.spendingInsight}
                </div>
                {r.prevMonthTotal > 0 && (
                  <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 4 }}>
                    {r.monthOverMonthDiff >= 0 ? 'Up' : 'Down'} {r.monthOverMonthPercent}% compared with last month.
                  </div>
                )}
              </TouchTiltCard>
            )}

            <TouchTiltCard style={{ padding: 16 }}>
              <h2 style={{ margin: '0 0 10px', fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 16 }}>
                30-Day Spending Trend
              </h2>
              <DailyTrendChart points={e.dailyTrend} currencySymbol={snapshot.currencySymbol} />
            </TouchTiltCard>

            <TouchTiltCard style={{ padding: 16 }}>
              <h2 style={{ margin: '0 0 12px', fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 16 }}>
                Category Breakdown
              </h2>
              <CategoryBars totals={e.categoryTotals} currencySymbol={snapshot.currencySymbol} />
            </TouchTiltCard>
          </div>
        )}
      </div>
    </main>
  );
};

const MetricCard: React.FC<{
  label: string;
  value: string;
  sub?: string;
  icon: React.ReactNode;
  tint: string;
  soft: string;
}> = ({ label, value, sub, icon, tint, soft }) => (
  <TouchTiltCard
    style={{
      padding: 15,
      minHeight: 118,
      display: 'flex',
      flexDirection: 'column',
      justifyContent: 'space-between',
    }}
  >
    <div className="icon-well" style={{ width: 38, height: 38, background: soft, color: tint }}>
      {icon}
    </div>
    <div style={{ marginTop: 10 }}>
      <div className="num-tabular" style={{ fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 21, lineHeight: 1.15 }}>
        {value}
      </div>
      <div style={{ fontSize: 12, color: 'var(--text-secondary)', marginTop: 2 }}>{label}</div>
      {sub && <div style={{ fontSize: 11, fontWeight: 700, color: tint, marginTop: 2 }}>{sub}</div>}
    </div>
  </TouchTiltCard>
);
