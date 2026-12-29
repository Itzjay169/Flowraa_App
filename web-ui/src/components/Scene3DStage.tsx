import React, { useEffect, useRef } from 'react';
import { Canvas, useFrame } from '@react-three/fiber';
import * as THREE from 'three';

export type SculptureKind = 'home' | 'focus' | 'shield' | 'intro';

interface Scene3DStageProps {
  kind: SculptureKind;
  accentHex: string;
  secondaryHex: string;
  progress?: number;
  active?: boolean;
  size?: number;
  paused: boolean;
  isDark: boolean;
  reduceMotion: boolean;
  lowEndTier: boolean;
  onIntroComplete?: () => void;
}

const tokenVal = (name: string, fallback: string) =>
  getComputedStyle(document.documentElement).getPropertyValue(name).trim() || fallback;

const SculptureMesh: React.FC<{
  kind: SculptureKind;
  accentHex: string;
  secondaryHex: string;
  progress: number;
  active: boolean;
  paused: boolean;
  onIntroComplete?: () => void;
}> = ({ kind, accentHex, secondaryHex, progress, active, paused, onIntroComplete }) => {
  const rootRef = useRef<THREE.Group>(null);
  const ringRef = useRef<THREE.Mesh>(null);
  const arcRef = useRef<THREE.Mesh>(null);
  const coreRef = useRef<THREE.Mesh>(null);
  const matRef = useRef<THREE.MeshPhysicalMaterial>(null);
  const startedAt = useRef<number | null>(null);
  const finishedRef = useRef(false);
  const gyroRef = useRef({ x: 0, y: 0 });

  useEffect(() => {
    if (kind !== 'home' || paused) return;
    const onOrient = (ev: DeviceOrientationEvent) => {
      gyroRef.current.x = Math.max(-1, Math.min(1, ((ev.beta ?? 40) - 40) / 35));
      gyroRef.current.y = Math.max(-1, Math.min(1, (ev.gamma ?? 0) / 35));
    };
    window.addEventListener('deviceorientation', onOrient, { passive: true });
    return () => window.removeEventListener('deviceorientation', onOrient);
  }, [kind, paused]);

  const lockHex = tokenVal('--orb-lock', accentHex);
  const doneHex = tokenVal('--orb-complete', accentHex);
  const targetHex = active ? (kind === 'home' || kind === 'shield' ? lockHex : accentHex) : progress >= 1 ? doneHex : accentHex;
  const targetColor = new THREE.Color(targetHex);

  useFrame((state, delta) => {
    if (paused) return;
    const t = state.clock.elapsedTime;
    const dt = Math.min(delta, 0.05);

    if (kind === 'intro') {
      if (startedAt.current === null) startedAt.current = t;
      const p = Math.min(1, (t - startedAt.current) / 1.15);
      const eased = 1 - Math.pow(1 - p, 3);
      if (rootRef.current) {
        rootRef.current.rotation.y = (1 - eased) * Math.PI * 1.1;
        rootRef.current.rotation.x = Math.sin(eased * Math.PI) * 0.24;
        rootRef.current.scale.setScalar(0.72 + eased * 0.28);
      }
      if (ringRef.current) ringRef.current.rotation.z = eased * Math.PI * 0.75;
      if (p >= 1 && !finishedRef.current) {
        finishedRef.current = true;
        onIntroComplete?.();
      }
      return;
    }

    if (rootRef.current) {
      rootRef.current.rotation.y = THREE.MathUtils.lerp(
        rootRef.current.rotation.y,
        gyroRef.current.y * 0.55 + Math.sin(t * 0.45) * 0.14,
        dt * 4,
      );
      rootRef.current.rotation.x = THREE.MathUtils.lerp(
        rootRef.current.rotation.x,
        gyroRef.current.x * 0.4 + Math.cos(t * 0.36) * 0.08,
        dt * 4,
      );
    }
    if (ringRef.current) ringRef.current.rotation.z += dt * (active ? 0.55 : 0.16);
    if (arcRef.current) arcRef.current.rotation.z -= dt * (active ? 0.4 : 0.22);
    if (coreRef.current) {
      const breathe = 1 + Math.sin(t * (active ? 2.6 : 1.4)) * (active ? 0.045 : 0.025);
      coreRef.current.scale.setScalar(breathe);
      coreRef.current.rotation.y += dt * (kind === 'shield' ? 0.18 : 0.24);
    }
    if (matRef.current) matRef.current.color.lerp(targetColor, dt * 3);
  });

  return (
    <group ref={rootRef}>
      <mesh ref={coreRef}>
        {kind === 'shield' ? (
          <octahedronGeometry args={[0.78, 0]} />
        ) : (
          <icosahedronGeometry args={[0.68, kind === 'intro' ? 1 : 2]} />
        )}
        <meshPhysicalMaterial
          ref={matRef}
          color={accentHex}
          metalness={kind === 'shield' ? 0.62 : 0.38}
          roughness={0.18}
          clearcoat={1}
          clearcoatRoughness={0.08}
          reflectivity={0.95}
          emissive={active ? tokenVal('--orb-emissive-lock', accentHex) : tokenVal('--orb-emissive-calm', accentHex)}
          emissiveIntensity={active ? 0.52 : 0.26}
        />
      </mesh>
      <mesh ref={ringRef} rotation={[Math.PI * 0.16, 0, 0]}>
        <torusGeometry args={[1.1, 0.052, 20, 72]} />
        <meshPhysicalMaterial color={secondaryHex} metalness={0.85} roughness={0.2} clearcoat={0.75} />
      </mesh>
      <mesh ref={arcRef} rotation={[Math.PI * 0.38, Math.PI * 0.16, 0]}>
        <torusGeometry args={[1.34, 0.022, 16, 72, Math.PI * (kind === 'focus' ? Math.max(0.25, progress * 2) : 1.45)]} />
        <meshStandardMaterial
          color={active ? tokenVal('--orb-ring-lock', secondaryHex) : accentHex}
          emissive={active ? tokenVal('--orb-arc-lock', accentHex) : accentHex}
          emissiveIntensity={0.6}
        />
      </mesh>
    </group>
  );
};

/**
 * Single reusable WebGL 3D stage (strictly max 1 Canvas per screen).
 * Pauses on hide/background, disposes on unmount, degrades cleanly on low-end / reduced motion.
 */
export const Scene3DStage: React.FC<Scene3DStageProps> = ({
  kind,
  accentHex,
  secondaryHex,
  progress = 0,
  active = false,
  size = 114,
  paused,
  isDark,
  reduceMotion,
  lowEndTier,
  onIntroComplete,
}) => {
  if (reduceMotion || lowEndTier) {
    return (
      <div
        aria-hidden="true"
        style={{
          width: size * 0.78,
          height: size * 0.78,
          borderRadius: kind === 'shield' ? 24 : '50%',
          background: `radial-gradient(circle at 30% 26%, var(--rim-light) 0%, ${
            active ? 'var(--orb-lock)' : accentHex
          } 48%, transparent 78%)`,
          boxShadow: `0 0 26px color-mix(in srgb, ${accentHex} 45%, transparent)`,
          opacity: isDark ? 0.92 : 0.78,
          flexShrink: 0,
        }}
      />
    );
  }

  return (
    <div
      aria-hidden="true"
      style={{
        width: size,
        height: size,
        flexShrink: 0,
        pointerEvents: 'none',
      }}
    >
      <Canvas
        dpr={[1, 1.5]}
        frameloop={paused ? 'never' : 'always'}
        camera={{ position: [0, 0, 4.75], fov: 36 }}
        gl={{
          antialias: true,
          alpha: true,
          powerPreference: 'low-power',
          preserveDrawingBuffer: false,
        }}
        onCreated={({ gl }) => {
          gl.domElement.addEventListener('webglcontextlost', (e) => {
            e.preventDefault();
            if (kind === 'intro') onIntroComplete?.();
          });
        }}
      >
        <ambientLight intensity={isDark ? 0.55 : 0.85} />
        <directionalLight position={[-3.5, 4.2, 4.5]} intensity={2.1} color="white" />
        <directionalLight position={[3, -2, -2]} intensity={0.75} color={accentHex} />
        <SculptureMesh
          kind={kind}
          accentHex={accentHex}
          secondaryHex={secondaryHex}
          progress={progress}
          active={active}
          paused={paused}
          onIntroComplete={onIntroComplete}
        />
      </Canvas>
    </div>
  );
};
