import React from 'react';
import { CheckCircle2, Download, ExternalLink, RefreshCw, ShieldCheck, XCircle } from 'lucide-react';
import type { UpdateStateInfo } from '../bridge/types';
import { sendToNative } from '../bridge/client';
import { DialogModal } from './Overlays';
import { TactileButton } from './TactileButton';

export const UpdateModal: React.FC<{ state: UpdateStateInfo; currentVersion: string }> = ({
  state,
  currentVersion,
}) => {
  if (state.kind === 'idle') return null;

  const dismiss = () => sendToNative({ type: 'UPDATE_DISMISS', payload: {} });

  return (
    <DialogModal
      title={
        state.kind === 'checking'
          ? 'Checking for updates'
          : state.kind === 'upToDate'
            ? "You're up to date"
            : state.kind === 'downloading'
              ? `Downloading v${state.version}`
              : state.kind === 'available'
                ? `Update Available`
                : state.kind === 'needsInstallPermission'
                  ? 'Allow App Installs'
                  : state.kind === 'readyToInstall'
                    ? 'Ready to Install'
                    : 'Update Error'
      }
      onClose={state.kind === 'downloading' ? () => {} : dismiss}
    >
      {state.kind === 'checking' && (
        <div style={{ textAlign: 'center', padding: '12px 0' }}>
          <RefreshCw size={32} color="var(--accent)" style={{ animation: 'spin 0.9s linear infinite' }} />
          <p style={{ color: 'var(--text-secondary)', fontSize: 13.5, marginBottom: 0 }}>
            Current version: v{currentVersion}
          </p>
        </div>
      )}

      {state.kind === 'upToDate' && (
        <div style={{ textAlign: 'center' }}>
          <CheckCircle2 size={38} color="var(--tone-success)" style={{ marginBottom: 10 }} />
          <p style={{ margin: '0 0 18px', fontSize: 14, color: 'var(--text-secondary)' }}>
            Flowraa v{state.currentVersion} is the latest release.
          </p>
          <TactileButton variant="primary" fullWidth onClick={dismiss}>Done</TactileButton>
        </div>
      )}

      {state.kind === 'available' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div style={{ fontSize: 14, fontWeight: 700, color: 'var(--accent)' }}>
            v{currentVersion} → v{state.version} ({state.sizeMbLabel})
          </div>
          <div style={{ fontSize: 12.5, color: 'var(--text-secondary)' }}>
            {state.apkFileName}
            {state.hasSha256 && (
              <div style={{ display: 'flex', alignItems: 'center', gap: 6, color: 'var(--tone-success)', marginTop: 6 }}>
                <ShieldCheck size={14} /> SHA-256 verified automatically
              </div>
            )}
          </div>
          <TactileButton variant="primary" fullWidth onClick={() => sendToNative({ type: 'UPDATE_DOWNLOAD', payload: {} })}>
            <Download size={16} /> Update Now
          </TactileButton>
          <div style={{ display: 'flex', justifyContent: 'space-between' }}>
            <TactileButton variant="ghost" onClick={dismiss}>Later</TactileButton>
            <TactileButton
              variant="ghost"
              onClick={() => sendToNative({ type: 'UPDATE_OPEN_BROWSER', payload: { url: state.downloadUrl } })}
            >
              <ExternalLink size={14} /> Browser
            </TactileButton>
          </div>
        </div>
      )}

      {state.kind === 'downloading' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div style={{ height: 10, borderRadius: 999, background: 'var(--bg-muted)', overflow: 'hidden' }}>
            <div
              style={{
                width: `${Math.round(state.progress * 100)}%`,
                height: '100%',
                background: 'linear-gradient(90deg, var(--accent), var(--tone-purple))',
                transition: 'width 160ms linear',
              }}
            />
          </div>
          <div className="num-tabular" style={{ fontSize: 13, color: 'var(--text-secondary)', textAlign: 'center' }}>
            {state.downloadedMb} MB / {state.totalMb} MB ({Math.round(state.progress * 100)}%)
          </div>
          <TactileButton variant="soft" fullWidth onClick={() => sendToNative({ type: 'UPDATE_CANCEL', payload: {} })}>
            Cancel
          </TactileButton>
        </div>
      )}

      {(state.kind === 'needsInstallPermission' || state.kind === 'readyToInstall') && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          <p style={{ margin: 0, fontSize: 13.5, color: 'var(--text-secondary)' }}>
            {state.kind === 'needsInstallPermission'
              ? 'Allow Flowraa to install updates from this source, then tap Install.'
              : `Flowraa v${state.version} is downloaded and ready.`}
          </p>
          <TactileButton variant="primary" fullWidth onClick={() => sendToNative({ type: 'UPDATE_INSTALL', payload: {} })}>
            Install Update
          </TactileButton>
          <TactileButton variant="ghost" fullWidth onClick={dismiss}>Later</TactileButton>
        </div>
      )}

      {state.kind === 'error' && (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12, textAlign: 'center' }}>
          <XCircle size={36} color="var(--tone-danger)" style={{ margin: '0 auto' }} />
          <p style={{ margin: 0, fontSize: 13.5, color: 'var(--text-secondary)' }}>{state.message}</p>
          <TactileButton
            variant="soft"
            fullWidth
            onClick={() =>
              sendToNative({ type: 'UPDATE_OPEN_BROWSER', payload: { url: state.fallbackUrl ?? undefined } })
            }
          >
            <ExternalLink size={15} /> Open Releases Page
          </TactileButton>
          <TactileButton variant="primary" fullWidth onClick={dismiss}>Close</TactileButton>
        </div>
      )}
    </DialogModal>
  );
};
