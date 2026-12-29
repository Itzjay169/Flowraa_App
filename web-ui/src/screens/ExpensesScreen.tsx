import React, { useMemo, useState } from 'react';
import { Calendar, Plus, ReceiptText, Search, Trash2, Wallet, X } from 'lucide-react';
import type { AppSnapshot, ExpenseItem } from '../bridge/types';
import { sendToNative, triggerHaptic } from '../bridge/client';
import { TouchTiltCard } from '../components/TouchTiltCard';
import { TactileButton } from '../components/TactileButton';
import { DialogModal } from '../components/Overlays';

type GroupMode = 'day' | 'week' | 'month';

function groupKey(dateIso: string, mode: GroupMode): string {
  if (mode === 'day') return dateIso;
  if (mode === 'month') return dateIso.slice(0, 7);
  const d = new Date(`${dateIso}T12:00:00`);
  const diff = (d.getDay() + 6) % 7;
  d.setDate(d.getDate() - diff);
  return `Week of ${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

export const ExpensesScreen: React.FC<{
  snapshot: AppSnapshot;
  onAddExpense: () => void;
  onEditExpense: (e: ExpenseItem) => void;
}> = ({ snapshot, onAddExpense, onEditExpense }) => {
  const [groupBy, setGroupBy] = useState<GroupMode>('day');
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('All');
  const [pendingDelete, setPendingDelete] = useState<ExpenseItem | null>(null);

  const cats = useMemo(() => ['All', ...snapshot.constants.expenseCategories], [snapshot.constants.expenseCategories]);
  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    return snapshot.expenses.filter((e) => {
      const catOk = category === 'All' || e.category === category;
      const qOk = !q || e.category.toLowerCase().includes(q) || e.note.toLowerCase().includes(q);
      return catOk && qOk;
    });
  }, [snapshot.expenses, query, category]);

  const groups = useMemo(() => {
    const map = new Map<string, { label: string; total: number; items: ExpenseItem[] }>();
    filtered.forEach((item) => {
      const k = groupKey(item.date, groupBy);
      const cur = map.get(k) ?? { label: k, total: 0, items: [] };
      cur.total += item.amount;
      cur.items.push(item);
      map.set(k, cur);
    });
    return Array.from(map.values());
  }, [filtered, groupBy]);

  const budget = snapshot.monthlyBudget;
  const monthSpent = snapshot.expenseStats.monthTotal;
  const budgetPct = budget > 0 ? Math.min(100, Math.round((monthSpent / budget) * 100)) : 0;
  const overBudget = budget > 0 && monthSpent > budget;
  const groupIdx = groupBy === 'day' ? 0 : groupBy === 'week' ? 1 : 2;

  return (
    <main className="screen-scroll screen-stage">
      <div className="screen-container">
        <header>
          <h1 style={{ margin: 0, fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: '1.65rem', letterSpacing: '-0.03em' }}>
            Expenses
          </h1>
        </header>

        <div className="two-col-grid">
          <TouchTiltCard style={{ padding: 16 }}>
            <div className="icon-well" style={{ width: 40, height: 40, background: 'var(--tone-orange-soft)', color: 'var(--tone-orange)' }}>
              <Calendar size={18} />
            </div>
            <div className="num-tabular" style={{ marginTop: 12, fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 23 }}>
              {snapshot.expenseStats.todayFormatted}
            </div>
            <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>Today</div>
          </TouchTiltCard>

          <TouchTiltCard style={{ padding: 16 }}>
            <div className="icon-well" style={{ width: 40, height: 40, background: 'var(--tone-danger-soft)', color: 'var(--tone-danger)' }}>
              <Wallet size={18} />
            </div>
            <div className="num-tabular" style={{ marginTop: 12, fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 23 }}>
              {snapshot.expenseStats.monthFormatted}
            </div>
            <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>This Month</div>
          </TouchTiltCard>
        </div>

        {budget > 0 && (
          <TouchTiltCard style={{ padding: 14 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 8 }}>
              <span style={{ fontWeight: 700 }}>Monthly Budget</span>
              <span className="num-tabular" style={{ fontWeight: 700, color: overBudget ? 'var(--tone-danger)' : 'var(--tone-success)' }}>
                {snapshot.currencySymbol}
                {Math.round(monthSpent).toLocaleString('en-IN')} / {snapshot.currencySymbol}
                {Math.round(budget).toLocaleString('en-IN')} ({budgetPct}%)
              </span>
            </div>
            <div style={{ height: 9, borderRadius: 999, background: 'var(--bg-muted)', overflow: 'hidden', boxShadow: 'var(--shadow-inset)' }}>
              <div
                style={{
                  width: `${budgetPct}%`,
                  height: '100%',
                  borderRadius: 999,
                  background: overBudget
                    ? 'var(--tone-danger)'
                    : 'linear-gradient(90deg, var(--tone-success), var(--accent))',
                  transition: 'width 420ms var(--ease-out)',
                }}
              />
            </div>
          </TouchTiltCard>
        )}

        <h2 style={{ margin: '4px 0 0', fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 17.5 }}>
          Recent Expenses
        </h2>

        <div className="segmented" style={{ gridTemplateColumns: 'repeat(3, minmax(0, 1fr))' }}>
          <div
            className="segmented-thumb"
            style={{ width: 'calc((100% - 8px) / 3)', transform: `translate3d(${groupIdx * 100}%, 0, 0)` }}
          />
          {(['day', 'week', 'month'] as GroupMode[]).map((m) => (
            <button
              key={m}
              type="button"
              className="segmented-btn"
              data-active={groupBy === m}
              onClick={() => {
                triggerHaptic('tick');
                setGroupBy(m);
              }}
            >
              {m[0].toUpperCase() + m.slice(1)}
            </button>
          ))}
        </div>

        <div style={{ position: 'relative' }}>
          <Search size={17} color="var(--text-muted)" style={{ position: 'absolute', left: 14, top: '50%', transform: 'translateY(-50%)', pointerEvents: 'none' }} />
          <input
            className="glass-input"
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search expenses..."
            style={{ paddingLeft: 42, paddingRight: query ? 44 : 14 }}
          />
          {query && (
            <button
              type="button"
              aria-label="Clear search"
              onClick={() => setQuery('')}
              style={{
                position: 'absolute',
                right: 6,
                top: '50%',
                transform: 'translateY(-50%)',
                width: 38,
                height: 38,
                border: 0,
                background: 'transparent',
                color: 'var(--text-secondary)',
                cursor: 'pointer',
              }}
            >
              <X size={17} />
            </button>
          )}
        </div>

        <div className="chip-row">
          {cats.map((c) => (
            <button
              key={c}
              type="button"
              className="glass-chip"
              data-selected={category === c}
              onClick={() => {
                triggerHaptic('tick');
                setCategory(c);
              }}
            >
              {c}
            </button>
          ))}
        </div>

        {groups.length === 0 ? (
          <TouchTiltCard
            style={{
              padding: '22px 20px',
              textAlign: 'center',
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              gap: 10,
              marginBottom: 12,
            }}
          >
            <div className="icon-well" style={{ width: 54, height: 54, borderRadius: 18, background: 'var(--tone-orange-soft)', color: 'var(--tone-orange)' }}>
              <ReceiptText size={25} />
            </div>
            <div style={{ fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 16.5 }}>
              No expenses yet
            </div>
            <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
              Log your first expense to track daily spending.
            </div>
            <div style={{ marginTop: 4 }}>
              <TactileButton variant="primary" onClick={onAddExpense}>
                <Plus size={17} />
                Add Expense
              </TactileButton>
            </div>
          </TouchTiltCard>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
            {groups.map((g) => (
              <section key={g.label}>
                <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 12.5, fontWeight: 700, color: 'var(--text-secondary)', marginBottom: 8, padding: '0 2px' }}>
                  <span>{g.label}</span>
                  <span className="num-tabular">{snapshot.currencySymbol}{g.total.toFixed(0)}</span>
                </div>
                <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
                  {g.items.map((item) => (
                    <TouchTiltCard key={item.id} onClick={() => onEditExpense(item)} style={{ padding: 13 }}>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                        <div className="icon-well" style={{ width: 42, height: 42, background: 'var(--bg-muted)', color: 'var(--tone-orange)' }}>
                          <ReceiptText size={18} />
                        </div>
                        <div style={{ flex: 1, minWidth: 0 }}>
                          <div style={{ fontWeight: 700, fontSize: 14.5 }}>{item.category}</div>
                          <div style={{ fontSize: 12, color: 'var(--text-secondary)' }}>
                            {item.note || item.paymentMethod}
                          </div>
                        </div>
                        <div style={{ textAlign: 'right' }}>
                          <div className="num-tabular" style={{ fontWeight: 800, fontSize: 15 }}>
                            {item.amountFormatted}
                          </div>
                          <div style={{ fontSize: 11, color: 'var(--text-muted)' }}>{item.paymentMethod}</div>
                        </div>
                        <button
                          type="button"
                          aria-label={`Delete ${item.category}`}
                          onClick={(e) => {
                            e.stopPropagation();
                            setPendingDelete(item);
                          }}
                          style={{ width: 42, height: 42, border: 0, background: 'transparent', color: 'var(--tone-danger)', cursor: 'pointer', flexShrink: 0 }}
                        >
                          <Trash2 size={17} />
                        </button>
                      </div>
                    </TouchTiltCard>
                  ))}
                </div>
              </section>
            ))}
          </div>
        )}
      </div>

      {groups.length > 0 && (
        <button type="button" className="fab" aria-label="Add expense" onClick={onAddExpense}>
          <Plus size={25} />
        </button>
      )}

      {pendingDelete && (
        <DialogModal title="Delete Expense" onClose={() => setPendingDelete(null)}>
          <p style={{ margin: '0 0 18px', fontSize: 14, color: 'var(--text-secondary)' }}>
            Delete {pendingDelete.amountFormatted} ({pendingDelete.category})?
          </p>
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
            <TactileButton variant="soft" onClick={() => setPendingDelete(null)}>Cancel</TactileButton>
            <TactileButton
              variant="danger"
              haptic="reject"
              onClick={() => {
                sendToNative({ type: 'EXPENSE_DELETE', payload: { expenseId: pendingDelete.id } });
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
