import React, { useMemo } from 'react';
import { Trophy } from 'lucide-react';
import type { CelebrationPayload } from '../bridge/types';
import { DialogModal } from './Overlays';
import { TactileButton } from './TactileButton';

export const CelebrationModal: React.FC<{
  payload: CelebrationPayload;
  reduceMotion: boolean;
  onDismiss: () => void;
}> = ({ payload, reduceMotion, onDismiss }) => {
  const pieces = useMemo(() => {
    const colors = ['var(--accent)', 'var(--tone-success)', 'var(--tone-warning)', 'var(--tone-purple)', 'var(--tone-info)'];
    return Array.from({ length: 28 }, (_, i) => {
      const angle = (i / 28) * Math.PI * 2;
      const dist = 110 + (i % 5) * 32;
      return {
        cx: `${Math.round(Math.cos(angle) * dist)}px`,
        cy: `${Math.round(Math.sin(angle) * dist + 70)}px`,
        color: colors[i % colors.length],
        delay: `${(i % 6) * 25}ms`,
      };
    });
  }, []);

  return (
    <>
      {!reduceMotion &&
        pieces.map((p, idx) => (
          <span
            key={idx}
            aria-hidden="true"
            className="confetti-piece"
            style={
              {
                left: '50%',
                top: '44%',
                background: p.color,
                animationDelay: p.delay,
                '--cx': p.cx,
                '--cy': p.cy,
              } as React.CSSProperties
            }
          />
        ))}
      <DialogModal title={payload.title} onClose={onDismiss}>
        <div style={{ textAlign: 'center', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 12 }}>
          <div className="icon-well" style={{ width: 68, height: 68, borderRadius: 22, background: 'var(--tone-success-soft)', color: 'var(--tone-success)' }}>
            <Trophy size={34} />
          </div>
          <p style={{ margin: 0, fontSize: 14, color: 'var(--text-secondary)' }}>{payload.subtitle}</p>
          {(payload.durationMinutes != null || payload.blockedAttempts != null) && (
            <div className="two-col-grid" style={{ width: '100%', padding: 12, borderRadius: 14, background: 'var(--bg-muted)' }}>
              {payload.durationMinutes != null && (
                <div>
                  <div className="num-tabular" style={{ fontWeight: 800, fontSize: 20, color: 'var(--accent)' }}>
                    {payload.durationMinutes}m
                  </div>
                  <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>Focused Time</div>
                </div>
              )}
              {payload.blockedAttempts != null && (
                <div>
                  <div className="num-tabular" style={{ fontWeight: 800, fontSize: 20, color: 'var(--tone-warning)' }}>
                    {payload.blockedAttempts}
                  </div>
                  <div style={{ fontSize: 11.5, color: 'var(--text-secondary)' }}>Blocked</div>
                </div>
              )}
            </div>
          )}
          <TactileButton variant="primary" fullWidth onClick={onDismiss}>
            Awesome
          </TactileButton>
        </div>
      </DialogModal>
    </>
  );
};
