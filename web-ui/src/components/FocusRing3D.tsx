import React, { useEffect, useRef } from 'react';
import gsap from 'gsap';

interface FocusRing3DProps {
  progress: number; // 0..1
  size?: number;
  strokeWidth?: number;
  color?: string;
  children?: React.ReactNode;
}

/**
 * Glass-bezel circular progress ring with specular arc highlight.
 */
export const FocusRing3D: React.FC<FocusRing3DProps> = ({
  progress,
  size = 46,
  strokeWidth = 4.5,
  color = 'var(--tone-success)',
  children,
}) => {
  const arcRef = useRef<SVGCircleElement>(null);
  const clamped = Math.max(0, Math.min(1, progress));
  const r = (size - strokeWidth) / 2;
  const circumference = 2 * Math.PI * r;
  const targetOffset = circumference * (1 - clamped);

  useEffect(() => {
    if (!arcRef.current) return;
    gsap.to(arcRef.current, {
      strokeDashoffset: targetOffset,
      duration: 0.72,
      ease: 'power3.out',
    });
  }, [targetOffset]);

  return (
    <div
      style={{
        position: 'relative',
        width: size,
        height: size,
        flexShrink: 0,
        borderRadius: '50%',
        background: 'var(--bg-muted)',
        boxShadow: 'var(--shadow-inset)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
      }}
    >
      <svg
        width={size}
        height={size}
        viewBox={`0 0 ${size} ${size}`}
        style={{ transform: 'rotate(-90deg)' }}
        aria-hidden="true"
      >
        <circle
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke="var(--border-subtle)"
          strokeWidth={strokeWidth}
        />
        <circle
          ref={arcRef}
          cx={size / 2}
          cy={size / 2}
          r={r}
          fill="none"
          stroke={color}
          strokeWidth={strokeWidth}
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={circumference}
          style={{
            opacity: clamped > 0 ? 1 : 0,
            transition: 'opacity 200ms var(--ease-out)',
            filter: `drop-shadow(0 0 6px color-mix(in srgb, ${color} 55%, transparent))`,
          }}
        />
      </svg>
      <div
        style={{
          position: 'absolute',
          inset: 0,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
        }}
      >
        {children}
      </div>
    </div>
  );
};
