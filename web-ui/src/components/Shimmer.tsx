import React from 'react';

export const HomeShimmer: React.FC = () => (
  <div className="home-container" aria-busy="true" aria-label="Loading dashboard">
    <div className="shimmer" style={{ height: 54, width: '70%' }} />
    <div className="shimmer" style={{ height: 112 }} />
    <div className="shimmer" style={{ height: 96 }} />
    <div style={{ display: 'grid', gridTemplateColumns: 'repeat(4, minmax(0, 1fr))', gap: 10 }}>
      {[0, 1, 2, 3].map((i) => (
        <div key={i} className="shimmer" style={{ height: 86 }} />
      ))}
    </div>
    <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
      <div className="shimmer" style={{ height: 116 }} />
      <div className="shimmer" style={{ height: 116 }} />
    </div>
    <div className="shimmer" style={{ height: 140 }} />
  </div>
);
