import React from 'react';
import flowraaLogoSrc from '../assets/flowraa-logo.png';
import vexoraLogoSrc from '../assets/vexora-logo.png';

export const FlowraaLogo: React.FC<{ size?: number; radius?: number; className?: string }> = ({
  size = 40,
  radius = 12,
  className = '',
}) => (
  <img
    src={flowraaLogoSrc}
    alt="Flowraa"
    width={size}
    height={size}
    className={className}
    style={{
      width: size,
      height: size,
      borderRadius: radius,
      objectFit: 'cover',
      flexShrink: 0,
      display: 'block',
      boxShadow: '0 4px 12px rgba(0, 0, 0, 0.28)',
    }}
  />
);

export const VexoraLogo: React.FC<{ size?: number; radius?: number; className?: string }> = ({
  size = 44,
  radius = 13,
  className = '',
}) => (
  <img
    src={vexoraLogoSrc}
    alt="Vexora Technology"
    width={size}
    height={size}
    className={className}
    style={{
      width: size,
      height: size,
      borderRadius: radius,
      objectFit: 'cover',
      flexShrink: 0,
      display: 'block',
      boxShadow: '0 4px 14px rgba(0, 0, 0, 0.34)',
    }}
  />
);

export const GitHubLogo: React.FC<{ size?: number }> = ({ size = 18 }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
    <path d="M12 .5C5.65.5.5 5.65.5 12c0 5.08 3.29 9.39 7.86 10.91.57.11.78-.25.78-.55 0-.27-.01-1.17-.02-2.12-3.2.7-3.87-1.36-3.87-1.36-.52-1.33-1.28-1.69-1.28-1.69-1.04-.71.08-.7.08-.7 1.15.08 1.76 1.18 1.76 1.18 1.03 1.76 2.69 1.25 3.35.96.1-.74.4-1.25.73-1.54-2.55-.29-5.23-1.28-5.23-5.67 0-1.25.45-2.28 1.18-3.08-.12-.29-.51-1.46.11-3.04 0 0 .96-.31 3.16 1.18a10.9 10.9 0 0 1 5.75 0c2.2-1.49 3.16-1.18 3.16-1.18.62 1.58.23 2.75.11 3.04.74.8 1.18 1.83 1.18 3.08 0 4.4-2.69 5.38-5.25 5.66.41.35.78 1.05.78 2.13 0 1.54-.01 2.78-.01 3.16 0 .31.21.67.79.55A11.51 11.51 0 0 0 23.5 12C23.5 5.65 18.35.5 12 .5Z" />
  </svg>
);

export const InstagramLogo: React.FC<{ size?: number }> = ({ size = 18 }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" aria-hidden="true">
    <defs>
      <linearGradient id="ig-brand-grad" x1="0%" y1="100%" x2="100%" y2="0%">
        <stop offset="0%" stopColor="#F58529" />
        <stop offset="35%" stopColor="#DD2A7B" />
        <stop offset="70%" stopColor="#8134AF" />
        <stop offset="100%" stopColor="#515BD4" />
      </linearGradient>
    </defs>
    <rect x="2" y="2" width="20" height="20" rx="6" fill="url(#ig-brand-grad)" />
    <circle cx="12" cy="12" r="4.2" fill="none" stroke="#FFFFFF" strokeWidth="1.9" />
    <circle cx="17.2" cy="6.8" r="1.2" fill="#FFFFFF" />
  </svg>
);

export const UpiLogo: React.FC<{ size?: number }> = ({ size = 18 }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" aria-hidden="true">
    <path d="M13.5 3 6.5 21h4.1l7-18h-4.1Z" fill="#097939" />
    <path d="M17.2 3 10.2 21h3.4L20.6 3h-3.4Z" fill="#ED752E" />
  </svg>
);

function renderFallbackBrandSvg(pkg: string): React.ReactNode | null {
  switch (pkg) {
    case 'com.google.android.youtube':
      return (
        <svg viewBox="0 0 40 40" width="100%" height="100%" aria-hidden="true">
          <rect width="40" height="40" rx="10" fill="#FF0000" />
          <path d="M16 13.5 27.5 20 16 26.5v-13Z" fill="#FFFFFF" />
        </svg>
      );
    case 'com.instagram.android':
      return (
        <svg viewBox="0 0 40 40" width="100%" height="100%" aria-hidden="true">
          <defs>
            <linearGradient id="ig-tile-grad" x1="0%" y1="100%" x2="100%" y2="0%">
              <stop offset="0%" stopColor="#F58529" />
              <stop offset="38%" stopColor="#DD2A7B" />
              <stop offset="72%" stopColor="#8134AF" />
              <stop offset="100%" stopColor="#515BD4" />
            </linearGradient>
          </defs>
          <rect width="40" height="40" rx="10" fill="url(#ig-tile-grad)" />
          <rect x="9.5" y="9.5" width="21" height="21" rx="6" fill="none" stroke="#FFFFFF" strokeWidth="2.4" />
          <circle cx="20" cy="20" r="5" fill="none" stroke="#FFFFFF" strokeWidth="2.4" />
          <circle cx="26.2" cy="13.8" r="1.5" fill="#FFFFFF" />
        </svg>
      );
    case 'com.facebook.katana':
      return (
        <svg viewBox="0 0 40 40" width="100%" height="100%" aria-hidden="true">
          <rect width="40" height="40" rx="10" fill="#1877F2" />
          <path
            d="M22.8 32V21.5h3.5l.6-4.1h-4.1v-2.6c0-1.2.3-2 2-2h2.2V9.1c-.4-.1-1.7-.2-3.2-.2-3.2 0-5.4 1.9-5.4 5.5v3h-3.6v4.1h3.6V32h4.4Z"
            fill="#FFFFFF"
          />
        </svg>
      );
    case 'com.whatsapp':
      return (
        <svg viewBox="0 0 40 40" width="100%" height="100%" aria-hidden="true">
          <rect width="40" height="40" rx="10" fill="#25D366" />
          <path
            d="M20 9.5a10.2 10.2 0 0 0-8.7 15.6L10 30.5l5.6-1.4A10.3 10.3 0 1 0 20 9.5Zm0 18.4c-1.5 0-3-.4-4.2-1.1l-.3-.2-3.3.8.9-3.2-.2-.3a8.2 8.2 0 1 1 7.1 4Z"
            fill="#FFFFFF"
          />
          <path
            d="M24.6 22.2c-.3-.1-1.5-.7-1.7-.8-.2-.1-.4-.1-.5.1-.2.2-.6.8-.7.9-.1.2-.3.2-.5.1-1.4-.7-2.4-1.3-3.4-2.9-.2-.3.2-.3.5-1 .1-.2 0-.3 0-.4-.1-.1-.5-1.3-.7-1.8-.2-.5-.4-.4-.5-.4h-.5c-.2 0-.4.1-.6.3-.2.2-.9.8-.9 2s.9 2.4 1 2.5c.1.2 1.8 2.8 4.4 3.9 1.6.7 2.3.8 3.1.6.5-.1 1.5-.6 1.7-1.2.2-.6.2-1.1.1-1.2 0-.1-.2-.2-.4-.3Z"
            fill="#FFFFFF"
          />
        </svg>
      );
    case 'com.snapchat.android':
      return (
        <svg viewBox="0 0 40 40" width="100%" height="100%" aria-hidden="true">
          <rect width="40" height="40" rx="10" fill="#FFFC00" />
          <path
            d="M20 9.8c-3.7 0-5.8 2.5-5.8 6 0 1.4.2 2.4.2 2.7-.2.1-.9.3-1.4.1-.6-.2-1-.1-1.2.3-.2.4.1.9.8 1.2.7.2 1.4.5 1.3 1-.3 1.1-1.8 3.4-4 3.9-.5.1-.6.6-.3.9.4.5 1.6.8 2.8 1 .2.1.3.7.6 1 .2.3.7.2 1.3.1.8-.1 1.8-.2 2.7.5.9.7 1.7 1.2 3 1.2s2.1-.5 3-1.2c.9-.7 1.9-.6 2.7-.5.6.1 1.1.2 1.3-.1.3-.3.4-.9.6-1 1.2-.2 2.4-.5 2.8-1 .3-.3.2-.8-.3-.9-2.2-.5-3.7-2.8-4-3.9-.1-.5.6-.8 1.3-1 .7-.3 1-.8.8-1.2-.2-.4-.6-.5-1.2-.3-.5.2-1.2 0-1.4-.1 0-.3.2-1.3.2-2.7 0-3.5-2.1-6-5.8-6Z"
            fill="#FFFFFF"
            stroke="#111111"
            strokeWidth="1.4"
            strokeLinejoin="round"
          />
        </svg>
      );
    case 'org.telegram.messenger':
      return (
        <svg viewBox="0 0 40 40" width="100%" height="100%" aria-hidden="true">
          <rect width="40" height="40" rx="10" fill="#229ED9" />
          <path
            d="M28.6 12.1 9.8 19.4c-.9.3-.9 1.6 0 1.9l4.8 1.5 11.1-7c.5-.3 1 .4.5.8l-9 8.1-.3 4.3c.5 0 .8-.2 1.1-.5l2.7-2.6 5.5 4.1c1 .6 1.8.3 2-.9l3.1-15.1c.3-1.3-.5-2-1.7-1.9Z"
            fill="#FFFFFF"
          />
        </svg>
      );
    case 'com.twitter.android':
      return (
        <svg viewBox="0 0 40 40" width="100%" height="100%" aria-hidden="true">
          <rect width="40" height="40" rx="10" fill="#0F1419" />
          <path
            d="M22.3 18.2 29.7 9.6h-1.8l-6.4 7.5-5.1-7.5H10.5l7.7 11.2-7.7 9h1.8l6.7-7.9 5.4 7.9h5.9l-8-11.6Zm-2.4 2.8-.8-1.1-6.2-8.9h2.7l5 7.2.8 1.1 6.5 9.3h-2.7l-5.3-7.6Z"
            fill="#FFFFFF"
          />
        </svg>
      );
    case 'com.reddit.frontpage':
      return (
        <svg viewBox="0 0 40 40" width="100%" height="100%" aria-hidden="true">
          <rect width="40" height="40" rx="10" fill="#FF4500" />
          <circle cx="20" cy="22.2" r="8.2" fill="#FFFFFF" />
          <circle cx="13" cy="18.2" r="2.2" fill="#FFFFFF" />
          <circle cx="27" cy="18.2" r="2.2" fill="#FFFFFF" />
          <path d="M20 14 21.8 9.2l4.4 1" fill="none" stroke="#FFFFFF" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />
          <circle cx="27.3" cy="10.4" r="1.7" fill="#FFFFFF" />
          <circle cx="16.9" cy="21.4" r="1.45" fill="#FF4500" />
          <circle cx="23.1" cy="21.4" r="1.45" fill="#FF4500" />
          <path d="M16.5 25.3c1 1 2.2 1.4 3.5 1.4s2.5-.4 3.5-1.4" fill="none" stroke="#FF4500" strokeWidth="1.5" strokeLinecap="round" />
        </svg>
      );
    case 'com.netflix.mediaclient':
      return (
        <svg viewBox="0 0 40 40" width="100%" height="100%" aria-hidden="true">
          <rect width="40" height="40" rx="10" fill="#141414" />
          <path d="M13 9h4.6v22H13V9Z" fill="#B20710" />
          <path d="M22.4 9H27v22h-4.6V9Z" fill="#B20710" />
          <path d="M13 9h4.6L27 31h-4.6L13 9Z" fill="#E50914" />
        </svg>
      );
    case 'com.discord':
      return (
        <svg viewBox="0 0 40 40" width="100%" height="100%" aria-hidden="true">
          <rect width="40" height="40" rx="10" fill="#5865F2" />
          <path
            d="M27.3 13.7a16.8 16.8 0 0 0-4.2-1.3c-.2.3-.4.8-.5 1.1a15.5 15.5 0 0 0-5.2 0c-.1-.3-.3-.8-.5-1.1-1.5.2-2.9.7-4.2 1.3-2.6 4-3.3 7.9-3 11.7a17 17 0 0 0 5.1 2.6c.4-.6.8-1.2 1.1-1.8-.6-.2-1.2-.5-1.7-.9l.4-.3c3.3 1.5 6.9 1.5 10.2 0l.4.3c-.5.4-1.1.7-1.7.9.3.6.7 1.2 1.1 1.8a17 17 0 0 0 5.1-2.6c.4-4.4-.7-8.3-2.4-11.7Zm-10.7 9.4c-1 0-1.9-.9-1.9-2s.8-2 1.9-2 1.9.9 1.9 2-.8 2-1.9 2Zm6.8 0c-1 0-1.9-.9-1.9-2s.8-2 1.9-2 1.9.9 1.9 2-.8 2-1.9 2Z"
            fill="#FFFFFF"
          />
        </svg>
      );
    default:
      return null;
  }
}

export const AppBrandIcon: React.FC<{
  packageName: string;
  appName: string;
  icon?: string | null;
  size?: number;
}> = ({ packageName, appName, icon, size = 40 }) => {
  if (icon) {
    return (
      <img
        src={icon}
        alt=""
        className="app-icon-img"
        style={{ width: size, height: size, borderRadius: Math.round(size * 0.27) }}
      />
    );
  }

  const brandSvg = renderFallbackBrandSvg(packageName);
  if (brandSvg) {
    return (
      <div
        aria-hidden="true"
        style={{
          width: size,
          height: size,
          borderRadius: Math.round(size * 0.27),
          overflow: 'hidden',
          flexShrink: 0,
          boxShadow: '0 3px 10px rgba(0, 0, 0, 0.28)',
        }}
      >
        {brandSvg}
      </div>
    );
  }

  const initial = (appName.trim().charAt(0) || '?').toUpperCase();
  return (
    <div
      className="icon-well"
      aria-hidden="true"
      style={{
        width: size,
        height: size,
        borderRadius: Math.round(size * 0.27),
        background: 'var(--accent-soft)',
        color: 'var(--accent)',
        fontWeight: 800,
        fontSize: Math.round(size * 0.44),
        fontFamily: 'var(--font-heading)',
      }}
    >
      {initial}
    </div>
  );
};
