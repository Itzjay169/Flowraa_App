import React from 'react';
import { Check, Minus } from 'lucide-react';
import { triggerHaptic } from '../bridge/client';

interface Switch3DProps {
  checked: boolean;
  onChange: (next: boolean) => void;
  ariaLabel: string;
  disabled?: boolean;
}

/**
 * Custom tactile 3D switch with spring motion, icon morph, glow, and haptics.
 */
export const Switch3D: React.FC<Switch3DProps> = ({
  checked,
  onChange,
  ariaLabel,
  disabled = false,
}) => (
  <button
    type="button"
    role="switch"
    aria-checked={checked}
    aria-label={ariaLabel}
    disabled={disabled}
    className="switch3d"
    data-checked={checked}
    onClick={(e) => {
      e.stopPropagation();
      if (disabled) return;
      triggerHaptic(checked ? 'light' : 'confirm');
      onChange(!checked);
    }}
  >
    <span className="switch3d-thumb" aria-hidden="true">
      {checked ? <Check size={13} strokeWidth={3} /> : <Minus size={12} strokeWidth={3} />}
    </span>
  </button>
);
