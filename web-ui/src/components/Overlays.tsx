import React from 'react';
import { X } from 'lucide-react';

interface SheetProps {
  title: string;
  onClose: () => void;
  children: React.ReactNode;
}

export const Sheet: React.FC<SheetProps> = ({ title, onClose, children }) => (
  <div
    className="overlay-backdrop sheet-backdrop"
    role="dialog"
    aria-modal="true"
    aria-label={title}
    onClick={onClose}
  >
    <div className="sheet-panel" onClick={(e) => e.stopPropagation()}>
      <div
        style={{
          width: 40,
          height: 4,
          borderRadius: 999,
          background: 'var(--border-strong)',
          margin: '0 auto 12px',
        }}
        aria-hidden="true"
      />
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', marginBottom: 14 }}>
        <h2 style={{ margin: 0, fontFamily: 'var(--font-heading)', fontSize: 19, fontWeight: 800 }}>
          {title}
        </h2>
        <button type="button" className="icon-btn" onClick={onClose} aria-label={`Close ${title}`}>
          <X size={18} />
        </button>
      </div>
      {children}
    </div>
  </div>
);

interface DialogModalProps {
  title: string;
  onClose: () => void;
  children: React.ReactNode;
}

export const DialogModal: React.FC<DialogModalProps> = ({ title, onClose, children }) => (
  <div
    className="overlay-backdrop"
    role="dialog"
    aria-modal="true"
    aria-label={title}
    onClick={onClose}
  >
    <div className="modal-panel" onClick={(e) => e.stopPropagation()}>
      <h2 style={{ margin: '0 0 10px', fontFamily: 'var(--font-heading)', fontSize: 19, fontWeight: 800 }}>
        {title}
      </h2>
      {children}
    </div>
  </div>
);
