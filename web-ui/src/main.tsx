import '@astryxdesign/core/astryx.css';
import '@astryxdesign/theme-neutral/theme.css';
import './styles/fonts.css';
import './styles/tokens.css';
import './styles/base.css';

import React from 'react';
import ReactDOM from 'react-dom/client';
import { App } from './App';

// Apply initial mode & preset immediately from host query params to avoid first-frame flash
const params = new URLSearchParams(window.location.search);
const initMode = params.get('mode');
const initPreset = params.get('preset');
if (initMode === 'light' || initMode === 'dark') {
  document.documentElement.dataset.mode = initMode;
  document.documentElement.style.colorScheme = initMode;
}
if (initPreset && ['indigo', 'neutral', 'matcha', 'stone', 'butter'].includes(initPreset)) {
  document.documentElement.dataset.preset = initPreset;
}

const rootEl = document.getElementById('root');
if (rootEl) {
  ReactDOM.createRoot(rootEl).render(
    <React.StrictMode>
      <App />
    </React.StrictMode>,
  );
}
