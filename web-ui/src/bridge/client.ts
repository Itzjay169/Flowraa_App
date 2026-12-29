import type { ClientMessage, HapticKind, HostMessage } from './types';

interface FlowraaBridgeObject {
  postMessage: (raw: string) => void;
  addEventListener: (event: 'message', cb: (ev: MessageEvent<string>) => void) => void;
  removeEventListener: (event: 'message', cb: (ev: MessageEvent<string>) => void) => void;
}

declare global {
  interface Window {
    FlowraaBridge?: FlowraaBridgeObject;
    __flowraaHandleBack?: () => boolean;
  }
}

type HostListener = (msg: HostMessage) => void;
const listeners = new Set<HostListener>();
let initialized = false;

function handleRawMessage(ev: MessageEvent<string>) {
  if (typeof ev.data !== 'string') return;
  try {
    const parsed = JSON.parse(ev.data) as HostMessage;
    if (!parsed || typeof parsed.type !== 'string') return;
    listeners.forEach((fn) => fn(parsed));
  } catch {
    // Ignore malformed messages
  }
}

export function initBridge(screen: string): boolean {
  const bridge = window.FlowraaBridge;
  if (!bridge) return false;
  if (!initialized) {
    bridge.addEventListener('message', handleRawMessage);
    initialized = true;
  }
  sendToNative({ type: 'WEB_READY', payload: { screen } });
  return true;
}

export function subscribeHost(listener: HostListener): () => void {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

export function sendToNative(message: ClientMessage): void {
  try {
    window.FlowraaBridge?.postMessage(JSON.stringify(message));
  } catch {
    // No-op in standalone browser previews
  }
}

export function triggerHaptic(kind: HapticKind = 'light'): void {
  sendToNative({ type: 'HAPTIC', payload: { kind } });
}

export function isNativeHost(): boolean {
  return Boolean(window.FlowraaBridge);
}
