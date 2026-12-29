import React, { useRef } from 'react';
import gsap from 'gsap';

interface TouchTiltCardProps {
  children: React.ReactNode;
  className?: string;
  style?: React.CSSProperties;
  onClick?: () => void;
  disabled?: boolean;
  maxTilt?: number;
  ariaLabel?: string;
  role?: string;
}

/**
 * Tactile 3D tilt surface following finger/pointer position with a moving specular highlight.
 * Uses strictly GPU-composited transform/opacity and never delays taps.
 */
export const TouchTiltCard: React.FC<TouchTiltCardProps> = ({
  children,
  className = '',
  style,
  onClick,
  disabled = false,
  maxTilt = 5.5,
  ariaLabel,
  role,
}) => {
  const ref = useRef<HTMLDivElement>(null);
  const sheenRef = useRef<HTMLDivElement>(null);
  const movedRef = useRef(false);

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (disabled || !ref.current) return;
    if (e.pointerType === 'mouse' && e.buttons === 0 && !window.matchMedia('(hover: hover)').matches) {
      return;
    }
    const rect = ref.current.getBoundingClientRect();
    if (!rect.width || !rect.height) return;
    const px = Math.min(1, Math.max(0, (e.clientX - rect.left) / rect.width));
    const py = Math.min(1, Math.max(0, (e.clientY - rect.top) / rect.height));
    const ry = (px - 0.5) * 2 * maxTilt;
    const rx = (0.5 - py) * 2 * maxTilt;
    movedRef.current = true;
    gsap.to(ref.current, {
      rotateX: rx,
      rotateY: ry,
      scale: e.buttons > 0 || e.pointerType === 'touch' ? 0.985 : 1.006,
      transformPerspective: 920,
      duration: 0.18,
      ease: 'power2.out',
      overwrite: 'auto',
    });
    if (sheenRef.current) {
      gsap.to(sheenRef.current, {
        opacity: 1,
        x: (px - 0.5) * 36,
        y: (py - 0.5) * 28,
        duration: 0.18,
        ease: 'power2.out',
        overwrite: 'auto',
      });
    }
  };

  const reset = () => {
    if (!ref.current || !movedRef.current) return;
    movedRef.current = false;
    gsap.to(ref.current, {
      rotateX: 0,
      rotateY: 0,
      scale: 1,
      duration: 0.42,
      ease: 'elastic.out(1, 0.55)',
      overwrite: 'auto',
    });
    if (sheenRef.current) {
      gsap.to(sheenRef.current, {
        opacity: 0,
        duration: 0.28,
        ease: 'power2.out',
        overwrite: 'auto',
      });
    }
  };

  const clickableProps = onClick
    ? {
        role: role ?? 'button',
        tabIndex: 0,
        onClick,
        onKeyDown: (e: React.KeyboardEvent) => {
          if (e.key === 'Enter' || e.key === ' ') {
            e.preventDefault();
            onClick();
          }
        },
      }
    : {};

  return (
    <div
      ref={ref}
      aria-label={ariaLabel}
      className={`glass-card ${onClick ? 'tactile-press' : ''} ${className}`}
      style={{
        transformStyle: 'preserve-3d',
        willChange: 'transform',
        cursor: onClick ? 'pointer' : undefined,
        ...style,
      }}
      onPointerDown={handlePointerMove}
      onPointerMove={handlePointerMove}
      onPointerUp={reset}
      onPointerCancel={reset}
      onPointerLeave={reset}
      {...clickableProps}
    >
      <div
        ref={sheenRef}
        aria-hidden="true"
        style={{
          position: 'absolute',
          inset: '-25%',
          pointerEvents: 'none',
          opacity: 0,
          background:
            'radial-gradient(circle at 42% 32%, rgba(255,255,255,0.20) 0%, rgba(255,255,255,0.05) 30%, transparent 62%)',
        }}
      />
      {children}
    </div>
  );
};
