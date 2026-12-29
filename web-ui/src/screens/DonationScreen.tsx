import React, { useState } from 'react';
import { ArrowLeft, CheckCircle2, Code2, Copy, ExternalLink, Heart } from 'lucide-react';
import type { AppSnapshot } from '../bridge/types';
import { sendToNative, triggerHaptic } from '../bridge/client';
import { TouchTiltCard } from '../components/TouchTiltCard';
import { TactileButton } from '../components/TactileButton';

const PRESET_AMOUNTS = [10, 20, 50, 100];

export const DonationScreen: React.FC<{
  snapshot: AppSnapshot;
  thankYou: boolean;
  onBack: () => void;
}> = ({ snapshot, thankYou, onBack }) => {
  const [selected, setSelected] = useState<number>(20);
  const [custom, setCustom] = useState('');

  const amount = custom.trim() ? Math.round(Number(custom) || 0) : selected;

  return (
    <main className="screen-scroll screen-scroll-no-nav screen-stage">
      <div className="screen-container">
        <div className="sub-topbar">
          <button type="button" className="icon-btn" onClick={onBack} aria-label="Back">
            <ArrowLeft size={20} />
          </button>
          <h1 className="sub-topbar-title">About the Developer</h1>
        </div>

        <TouchTiltCard className="glass-card-hero" style={{ padding: 20 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
            <div className="icon-well" style={{ width: 52, height: 52, background: 'var(--accent-soft)', color: 'var(--accent)' }}>
              <Code2 size={24} />
            </div>
            <div>
              <div style={{ fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 18 }}>
                {snapshot.constants.developerName}
              </div>
              <div style={{ fontSize: 13, color: 'var(--text-secondary)' }}>
                Lead Developer: {snapshot.constants.leadDeveloper}
              </div>
            </div>
          </div>
          <p style={{ margin: '14px 0 16px', fontSize: 13.5, color: 'var(--text-secondary)', whiteSpace: 'pre-line' }}>
            {snapshot.constants.tagline}
          </p>
          <div className="two-col-grid">
            <TactileButton
              variant="soft"
              onClick={() => sendToNative({ type: 'OPEN_URL', payload: { url: snapshot.constants.githubProfileUrl } })}
            >
              <ExternalLink size={15} /> GitHub
            </TactileButton>
            <TactileButton
              variant="soft"
              onClick={() => sendToNative({ type: 'OPEN_URL', payload: { url: snapshot.constants.instagramUrl } })}
            >
              <ExternalLink size={15} /> Instagram
            </TactileButton>
          </div>
        </TouchTiltCard>

        {thankYou && (
          <TouchTiltCard style={{ padding: 14 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 10, color: 'var(--tone-success)', fontWeight: 700, fontSize: 14 }}>
              <CheckCircle2 size={18} />
              Thank you for supporting independent student software.
            </div>
          </TouchTiltCard>
        )}

        <TouchTiltCard style={{ padding: 18 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10, marginBottom: 12 }}>
            <Heart size={20} color="var(--tone-orange)" />
            <h2 style={{ margin: 0, fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 17 }}>
              Support Flowraa
            </h2>
          </div>

          <div className="chip-wrap" style={{ marginBottom: 14 }}>
            {PRESET_AMOUNTS.map((a) => (
              <button
                key={a}
                type="button"
                className="glass-chip num-tabular"
                data-selected={!custom.trim() && selected === a}
                onClick={() => {
                  triggerHaptic('tick');
                  setCustom('');
                  setSelected(a);
                }}
              >
                ₹{a}
              </button>
            ))}
          </div>

          <label className="field-label" htmlFor="donate-custom">Custom Amount (INR)</label>
          <input
            id="donate-custom"
            className="glass-input num-tabular"
            type="number"
            inputMode="numeric"
            value={custom}
            onChange={(e) => setCustom(e.target.value)}
            placeholder="Enter amount"
            style={{ marginBottom: 14 }}
          />

          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            <TactileButton
              variant="primary"
              fullWidth
              haptic="confirm"
              disabled={!snapshot.constants.donationEnabled || amount <= 0}
              onClick={() => sendToNative({ type: 'DONATE_UPI', payload: { amount } })}
            >
              <Heart size={16} />
              Donate ₹{amount > 0 ? amount : 0} via UPI
            </TactileButton>

            <TactileButton
              variant="soft"
              fullWidth
              onClick={() =>
                sendToNative({
                  type: 'COPY_TEXT',
                  payload: { label: 'UPI ID', text: snapshot.constants.upiId },
                })
              }
            >
              <Copy size={15} />
              Copy UPI ID ({snapshot.constants.upiId})
            </TactileButton>
          </div>
        </TouchTiltCard>
      </div>
    </main>
  );
};
