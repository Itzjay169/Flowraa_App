import React from 'react';

interface WeeklyBarChartProps {
  labels: string[];
  counts: number[];
}

export const WeeklyBarChart: React.FC<WeeklyBarChartProps> = ({ labels, counts }) => {
  const maxVal = Math.max(1, ...counts);
  return (
    <div
      role="img"
      aria-label="Weekly completed tasks chart"
      style={{
        display: 'grid',
        gridTemplateColumns: `repeat(${Math.max(1, counts.length)}, minmax(0, 1fr))`,
        gap: 8,
        alignItems: 'end',
        height: 148,
        paddingTop: 18,
      }}
    >
      {counts.map((c, idx) => {
        const pct = Math.max(8, Math.round((c / maxVal) * 100));
        return (
          <div
            key={`${labels[idx]}-${idx}`}
            style={{
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              justifyContent: 'flex-end',
              height: '100%',
              gap: 6,
            }}
          >
            <span className="num-tabular" style={{ fontSize: 11, fontWeight: 700, color: 'var(--text-secondary)' }}>
              {c}
            </span>
            <div
              style={{
                width: '100%',
                maxWidth: 32,
                height: 92,
                borderRadius: 10,
                background: 'var(--bg-muted)',
                display: 'flex',
                alignItems: 'flex-end',
                overflow: 'hidden',
                boxShadow: 'var(--shadow-inset)',
              }}
            >
              <div
                style={{
                  width: '100%',
                  height: `${c === 0 ? 6 : pct}%`,
                  borderRadius: 10,
                  background:
                    c > 0
                      ? 'linear-gradient(180deg, var(--accent), var(--accent-deep))'
                      : 'var(--border-subtle)',
                  transition: 'height 520ms var(--ease-out)',
                }}
              />
            </div>
            <span style={{ fontSize: 11, fontWeight: 600, color: 'var(--text-muted)' }}>
              {labels[idx]}
            </span>
          </div>
        );
      })}
    </div>
  );
};

interface DailyTrendChartProps {
  points: Array<{ date: string; total: number }>;
  currencySymbol: string;
}

export const DailyTrendChart: React.FC<DailyTrendChartProps> = ({ points, currencySymbol }) => {
  if (points.length === 0) {
    return (
      <div style={{ padding: '20px 0', textAlign: 'center', color: 'var(--text-muted)', fontSize: 13 }}>
        No spending trend yet. Log expenses to see your curve.
      </div>
    );
  }
  const w = 320;
  const h = 120;
  const pad = 12;
  const maxVal = Math.max(1, ...points.map((p) => p.total));
  const coords = points.map((p, i) => {
    const x =
      points.length === 1
        ? w / 2
        : pad + (i / (points.length - 1)) * (w - pad * 2);
    const y = h - pad - (p.total / maxVal) * (h - pad * 2);
    return { x, y, p };
  });
  const lineD = coords.map((c, i) => `${i === 0 ? 'M' : 'L'} ${c.x} ${c.y}`).join(' ');
  const areaD = `${lineD} L ${coords[coords.length - 1].x} ${h - pad} L ${coords[0].x} ${h - pad} Z`;

  return (
    <div style={{ width: '100%' }}>
      <svg
        viewBox={`0 0 ${w} ${h}`}
        style={{ width: '100%', height: 140, display: 'block' }}
        role="img"
        aria-label="Daily spending trend chart"
      >
        <defs>
          <linearGradient id="trendGrad" x1="0" y1="0" x2="0" y2="1">
            <stop offset="0%" stopColor="var(--tone-orange)" stopOpacity="0.45" />
            <stop offset="100%" stopColor="var(--tone-orange)" stopOpacity="0.02" />
          </linearGradient>
        </defs>
        <path d={areaD} fill="url(#trendGrad)" />
        <path
          d={lineD}
          fill="none"
          stroke="var(--tone-orange)"
          strokeWidth="2.6"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        {coords.map((c, idx) => (
          <circle
            key={`${c.p.date}-${idx}`}
            cx={c.x}
            cy={c.y}
            r="3.2"
            fill="var(--bg-surface)"
            stroke="var(--tone-orange)"
            strokeWidth="2"
          />
        ))}
      </svg>
      <div
        style={{
          display: 'flex',
          justifyContent: 'space-between',
          fontSize: 11.5,
          color: 'var(--text-muted)',
          marginTop: 4,
        }}
      >
        <span>{points[0].date}</span>
        <span className="num-tabular" style={{ fontWeight: 700, color: 'var(--tone-orange)' }}>
          Peak: {currencySymbol}
          {Math.round(maxVal).toLocaleString('en-IN')}
        </span>
        <span>{points[points.length - 1].date}</span>
      </div>
    </div>
  );
};

interface CategoryBarsProps {
  totals: Record<string, number>;
  currencySymbol: string;
}

export const CategoryBars: React.FC<CategoryBarsProps> = ({ totals, currencySymbol }) => {
  const entries = Object.entries(totals).sort((a, b) => b[1] - a[1]);
  const sum = entries.reduce((acc, [, v]) => acc + v, 0);
  if (entries.length === 0 || sum <= 0) {
    return (
      <div style={{ padding: '14px 0', textAlign: 'center', color: 'var(--text-muted)', fontSize: 13 }}>
        No category breakdown yet.
      </div>
    );
  }
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 11 }}>
      {entries.map(([cat, amount]) => {
        const pct = Math.max(2, Math.round((amount / sum) * 100));
        return (
          <div key={cat}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 13, marginBottom: 4 }}>
              <span style={{ fontWeight: 700, color: 'var(--text-primary)' }}>{cat}</span>
              <span className="num-tabular" style={{ color: 'var(--text-secondary)', fontWeight: 600 }}>
                {currencySymbol}
                {Math.round(amount).toLocaleString('en-IN')} ({pct}%)
              </span>
            </div>
            <div
              style={{
                height: 8,
                borderRadius: 999,
                background: 'var(--bg-muted)',
                overflow: 'hidden',
                boxShadow: 'var(--shadow-inset)',
              }}
            >
              <div
                style={{
                  width: `${pct}%`,
                  height: '100%',
                  borderRadius: 999,
                  background: 'linear-gradient(90deg, var(--accent), var(--tone-purple))',
                  transition: 'width 480ms var(--ease-out)',
                }}
              />
            </div>
          </div>
        );
      })}
    </div>
  );
};
