import React, { useEffect, useState } from 'react';
import { ArrowLeft, Save, Trash2 } from 'lucide-react';
import type { AppSnapshot, ExpenseItem } from '../bridge/types';
import { sendToNative, subscribeHost, triggerHaptic } from '../bridge/client';
import { TouchTiltCard } from '../components/TouchTiltCard';
import { TactileButton } from '../components/TactileButton';
import { DialogModal } from '../components/Overlays';

export const AddEditExpenseScreen: React.FC<{
  snapshot: AppSnapshot;
  expense: ExpenseItem | null;
  onBack: () => void;
}> = ({ snapshot, expense, onBack }) => {
  const now = new Date();
  const defTime = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`;

  const [amount, setAmount] = useState(expense ? String(expense.amount) : '');
  const [category, setCategory] = useState(expense?.category ?? snapshot.constants.expenseCategories[0] ?? 'Food');
  const [paymentMethod, setPaymentMethod] = useState(expense?.paymentMethod ?? snapshot.constants.paymentMethods[0] ?? 'Cash');
  const [date, setDate] = useState(expense?.date ?? snapshot.todayDate);
  const [time, setTime] = useState(expense?.time || defTime);
  const [note, setNote] = useState(expense?.note ?? '');
  const [error, setError] = useState<string | null>(null);
  const [showDelete, setShowDelete] = useState(false);

  useEffect(() => {
    return subscribeHost((msg) => {
      if (msg.type === 'EXPENSE_SAVED') {
        triggerHaptic('confirm');
        onBack();
      } else if (msg.type === 'EXPENSE_SAVE_ERROR') {
        triggerHaptic('reject');
        setError(msg.payload.message);
      }
    });
  }, [onBack]);

  const submit = () => {
    const val = Number(amount.trim());
    if (!Number.isFinite(val) || val <= 0) {
      setError('Enter a valid amount greater than 0');
      return;
    }
    setError(null);
    sendToNative({
      type: 'EXPENSE_SAVE',
      payload: {
        id: expense?.id ?? null,
        amount: val,
        category,
        paymentMethod,
        date,
        time,
        note: note.trim(),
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
          <h1 className="sub-topbar-title">{expense ? 'Edit Expense' : 'Add Expense'}</h1>
          {expense && (
            <button
              type="button"
              className="icon-btn"
              aria-label="Delete expense"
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
              <label className="field-label" htmlFor="exp-amount">
                Amount ({snapshot.currencySymbol})
              </label>
              <input
                id="exp-amount"
                className="glass-input num-tabular"
                type="number"
                inputMode="decimal"
                step="0.01"
                value={amount}
                onChange={(e) => {
                  setAmount(e.target.value);
                  setError(null);
                }}
                placeholder="0.00"
                style={{ fontSize: 28, fontWeight: 800, minHeight: 62 }}
              />
              {error && (
                <div style={{ color: 'var(--tone-danger)', fontSize: 12.5, fontWeight: 600, marginTop: 6 }}>
                  {error}
                </div>
              )}
            </div>

            <div>
              <span className="field-label">Category</span>
              <div className="chip-wrap">
                {snapshot.constants.expenseCategories.map((c) => (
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
            </div>

            <div>
              <span className="field-label">Payment Method</span>
              <div className="chip-wrap">
                {snapshot.constants.paymentMethods.map((m) => (
                  <button
                    key={m}
                    type="button"
                    className="glass-chip"
                    data-selected={paymentMethod === m}
                    onClick={() => {
                      triggerHaptic('tick');
                      setPaymentMethod(m);
                    }}
                  >
                    {m}
                  </button>
                ))}
              </div>
            </div>

            <div className="two-col-grid">
              <div>
                <label className="field-label" htmlFor="exp-date">Date</label>
                <input
                  id="exp-date"
                  className="glass-input num-tabular"
                  type="date"
                  value={date}
                  onChange={(e) => setDate(e.target.value)}
                />
              </div>
              <div>
                <label className="field-label" htmlFor="exp-time">Time</label>
                <input
                  id="exp-time"
                  className="glass-input num-tabular"
                  type="time"
                  value={time}
                  onChange={(e) => setTime(e.target.value)}
                />
              </div>
            </div>

            <div>
              <label className="field-label" htmlFor="exp-note">Note (optional)</label>
              <input
                id="exp-note"
                className="glass-input"
                type="text"
                value={note}
                onChange={(e) => setNote(e.target.value)}
                placeholder="What was this for?"
              />
            </div>

            <TactileButton variant="primary" fullWidth haptic="confirm" onClick={submit}>
              <Save size={17} />
              {expense ? 'Save Changes' : 'Save Expense'}
            </TactileButton>
          </div>
        </TouchTiltCard>
      </div>

      {showDelete && expense && (
        <DialogModal title="Delete Expense" onClose={() => setShowDelete(false)}>
          <p style={{ margin: '0 0 18px', fontSize: 14, color: 'var(--text-secondary)' }}>
            Delete {expense.amountFormatted} ({expense.category})?
          </p>
          <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
            <TactileButton variant="soft" onClick={() => setShowDelete(false)}>Cancel</TactileButton>
            <TactileButton
              variant="danger"
              haptic="reject"
              onClick={() => {
                sendToNative({ type: 'EXPENSE_DELETE', payload: { expenseId: expense.id } });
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
