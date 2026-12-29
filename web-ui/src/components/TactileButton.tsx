import React, { useCallback } from 'react';
import { triggerHaptic } from '../bridge/client';
import type { HapticKind } from '../bridge/types';

interface TactileButtonProps {
  children: React.ReactNode;
  variant?: 'primary' | 'success' | 'danger' | 'soft' | 'ghost';
  onClick?: () => void;
  haptic?: HapticKind;
  fullWidth?: boolean;
  ariaLabel?: string;
  className?: string;
  style?: React.CSSProperties;
  type?: 'button' | 'submit';
  disabled?: boolean;
}

/**
 * Tactile 48dp+ button with press-down scale, diagonal specular light sweep,
 * radial touch ripple, and native haptic feedback.
 */
export const TactileButton: React.FC<TactileButtonProps> = ({
  children,
  variant = 'primary',
  onClick,
  haptic = 'light',
  fullWidth = false,
  ariaLabel,
  className = '',
  style,
  type = 'button',
  disabled = false,
}) => {
  const spawnRipple = useCallback((e: React.PointerEvent<HTMLButtonElement>) => {
    const btn = e.currentTarget;
    const rect = btn.getBoundingClientRect();
    const size = Math.max(rect.width, rect.height) * 0.65;
    const ripple = document.createElement('span');
    ripple.className = 'btn-ripple';
    ripple.style.width = `${size}px`;
    ripple.style.height = `${size}px`;
    ripple.style.left = `${e.clientX - rect.left - size / 2}px`;
    ripple.style.top = `${e.clientY - rect.top - size / 2}px`;
    btn.appendChild(ripple);
    window.setTimeout(() => ripple.remove(), 480);
  }, []);

  return (
    <button
      type={type}
      disabled={disabled}
      aria-label={ariaLabel}
      className={`tactile-btn tactile-btn-${variant} ${className}`}
      style={{ width: fullWidth ? '100%' : undefined, ...style }}
      onPointerDown={(e) => {
        if (disabled) return;
        spawnRipple(e);
        triggerHaptic(haptic);
      }}
      onClick={onClick}
    >
      <span className="tactile-btn-sweep" aria-hidden="true" />
      <span
        style={{
          position: 'relative',
          display: 'inline-flex',
          alignItems: 'center',
          justifyContent: 'center',
          gap: 8,
          zIndex: 1,
        }}
      >
        {children}
      </span>
    </button>
  );
};
