import React from 'react';
import {
  BarChart3,
  CalendarDays,
  Home,
  Settings,
  Wallet,
} from 'lucide-react';
import { triggerHaptic } from '../bridge/client';

export type MainTab = 'home' | 'timetable' | 'expenses' | 'reports' | 'settings';

const ITEMS: Array<{ id: MainTab; label: string; icon: React.ReactNode }> = [
  { id: 'home', label: 'Home', icon: <Home size={20} /> },
  { id: 'timetable', label: 'Timetable', icon: <CalendarDays size={20} /> },
  { id: 'expenses', label: 'Expenses', icon: <Wallet size={20} /> },
  { id: 'reports', label: 'Reports', icon: <BarChart3 size={20} /> },
  { id: 'settings', label: 'Settings', icon: <Settings size={20} /> },
];

interface BottomNavProps {
  active: MainTab;
  onSelect: (tab: MainTab) => void;
}

export const BottomNav: React.FC<BottomNavProps> = ({ active, onSelect }) => {
  const idx = Math.max(0, ITEMS.findIndex((i) => i.id === active));

  return (
    <nav className="bottom-nav-wrap" aria-label="Main navigation">
      <div className="bottom-nav">
        <div
          className="bottom-nav-pill"
          style={{ transform: `translate3d(${idx * 100}%, 0, 0)` }}
          aria-hidden="true"
        />
        {ITEMS.map((item) => {
          const isActive = item.id === active;
          return (
            <button
              key={item.id}
              type="button"
              className="bottom-nav-item"
              data-active={isActive}
              aria-current={isActive ? 'page' : undefined}
              onClick={() => {
                if (!isActive) {
                  triggerHaptic('tick');
                  onSelect(item.id);
                }
              }}
            >
              {item.icon}
              <span>{item.label}</span>
            </button>
          );
        })}
      </div>
    </nav>
  );
};
