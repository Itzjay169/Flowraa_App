import React, { useRef } from 'react';
import gsap from 'gsap';
import { useGSAP } from '@gsap/react';

gsap.registerPlugin(useGSAP);

interface SplitRevealTextProps {
  text: string;
  className?: string;
  style?: React.CSSProperties;
  as?: 'h1' | 'h2' | 'p' | 'span';
  reduceMotion?: boolean;
}

/**
 * React Bits-style word/char masked reveal powered by GSAP + useGSAP().
 * Animates strictly transform + opacity for 60fps mobile rendering.
 */
export const SplitRevealText: React.FC<SplitRevealTextProps> = ({
  text,
  className = '',
  style,
  as: Tag = 'h1',
  reduceMotion = false,
}) => {
  const scopeRef = useRef<HTMLDivElement>(null);
  const words = text.split(' ');

  useGSAP(
    () => {
      if (reduceMotion) return;
      gsap.from('.sr-word', {
        y: '105%',
        opacity: 0,
        duration: 0.52,
        stagger: 0.045,
        ease: 'power3.out',
        clearProps: 'transform,opacity',
      });
    },
    { scope: scopeRef, dependencies: [text, reduceMotion] },
  );

  return (
    <div ref={scopeRef} style={{ display: 'inline-block', width: '100%' }}>
      <Tag className={className} style={{ margin: 0, ...style }}>
        {words.map((word, idx) => (
          <span
            key={`${word}-${idx}`}
            style={{
              display: 'inline-block',
              overflow: 'hidden',
              verticalAlign: 'bottom',
              marginRight: idx < words.length - 1 ? '0.26em' : 0,
            }}
          >
            <span
              className="sr-word"
              style={{
                display: 'inline-block',
                willChange: 'transform, opacity',
              }}
            >
              {word}
            </span>
          </span>
        ))}
      </Tag>
    </div>
  );
};
