import React, { useEffect, useRef, useState } from 'react';
import { Theme } from '@astryxdesign/core/theme';
import { neutralTheme } from '@astryxdesign/theme-neutral';
import { initBridge, isNativeHost, sendToNative, subscribeHost } from './bridge/client';
import type {
  AppSnapshot,
  CelebrationPayload,
  ExpenseItem,
  SafeAreaInsets,
  ScreenName,
  TaskItem,
} from './bridge/types';
import { BottomNav, type MainTab } from './components/BottomNav';
import { Scene3DStage } from './components/Scene3DStage';
import { TactileButton } from './components/TactileButton';
import { UpdateModal } from './components/UpdateModal';
import { CelebrationModal } from './components/CelebrationModal';
import { OnboardingScreen } from './screens/OnboardingScreen';
import { HomeScreen } from './screens/HomeScreen';
import { TimetableScreen } from './screens/TimetableScreen';
import { AddEditTaskScreen } from './screens/AddEditTaskScreen';
import { ExpensesScreen } from './screens/ExpensesScreen';
import { AddEditExpenseScreen } from './screens/AddEditExpenseScreen';
import { ReportsScreen } from './screens/ReportsScreen';
import { StudyFocusScreen } from './screens/StudyFocusScreen';
import { StudyLockScreen } from './screens/StudyLockScreen';
import { SettingsScreen } from './screens/SettingsScreen';
import { DonationScreen } from './screens/DonationScreen';

const MAIN_TABS: MainTab[] = ['home', 'timetable', 'expenses', 'reports', 'settings'];

function applyInsets(insets: SafeAreaInsets) {
  const root = document.documentElement;
  root.style.setProperty('--inset-top', `${Math.max(0, insets.top)}px`);
  root.style.setProperty('--inset-right', `${Math.max(0, insets.right)}px`);
  root.style.setProperty('--inset-bottom', `${Math.max(0, insets.bottom)}px`);
  root.style.setProperty('--inset-left', `${Math.max(0, insets.left)}px`);
}

export const App: React.FC = () => {
  const [snapshot, setSnapshot] = useState<AppSnapshot | null>(null);
  const [activeTab, setActiveTab] = useState<MainTab>('home');
  const [screen, setScreen] = useState<ScreenName>('home');
  const [editingTask, setEditingTask] = useState<TaskItem | null>(null);
  const [taskInitDate, setTaskInitDate] = useState('');
  const [editingExpense, setEditingExpense] = useState<ExpenseItem | null>(null);
  const [focusTaskId, setFocusTaskId] = useState<number | null>(null);
  const [isPaused, setIsPaused] = useState(false);
  const [introOpen, setIntroOpen] = useState(false);
  const [toast, setToast] = useState<string | null>(null);
  const [celebration, setCelebration] = useState<CelebrationPayload | null>(null);
  const [donationThankYou, setDonationThankYou] = useState(false);

  const introDismissedRef = useRef(false);
  const restoredRef = useRef(false);
  const screenRef = useRef<ScreenName>('home');
  const tabRef = useRef<MainTab>('home');
  screenRef.current = screen;
  tabRef.current = activeTab;

  const toastTimer = useRef<number | null>(null);

  const showToast = (msg: string) => {
    setToast(msg);
    if (toastTimer.current) window.clearTimeout(toastTimer.current);
    toastTimer.current = window.setTimeout(() => setToast(null), 2600);
  };

  useEffect(() => {
    const unsub = subscribeHost((msg) => {
      if (msg.type === 'STATE_SNAPSHOT') {
        const s = msg.payload;
        setSnapshot(s);
        if (!restoredRef.current) {
          restoredRef.current = true;
          if (!s.isOnboardingComplete) {
            setScreen('onboarding');
          } else {
            const saved = s.uiStates?.active_tab as MainTab | undefined;
            if (saved && MAIN_TABS.includes(saved)) {
              setActiveTab(saved);
              setScreen(saved);
            }
          }
        }
        if (s.showLogoIntro && !introDismissedRef.current) {
          setIntroOpen(true);
        }
      } else if (msg.type === 'INSETS') {
        applyInsets(msg.payload);
      } else if (msg.type === 'LIFECYCLE') {
        setIsPaused(msg.payload.state !== 'active');
      } else if (msg.type === 'TOAST') {
        showToast(msg.payload.message);
      } else if (msg.type === 'CELEBRATION') {
        setCelebration(msg.payload);
      } else if (msg.type === 'DONATION_OPENED') {
        setDonationThankYou(true);
      } else if (msg.type === 'DEEP_LINK') {
        const route = msg.payload.route;
        if (route === 'study-lock') {
          setScreen('studyLock');
        } else if (route.startsWith('focus')) {
          const idMatch = route.match(/taskId=(\d+)/);
          setFocusTaskId(idMatch ? Number(idMatch[1]) : null);
          setScreen('focus');
        }
      }
    });

    initBridge('shell');

    const onVis = () => setIsPaused(document.hidden);
    document.addEventListener('visibilitychange', onVis);

    // Register Android back-button handler (closes open modal/sheet first)
    window.__flowraaHandleBack = () => {
      const openDialog = document.querySelector('[role="dialog"]');
      if (openDialog && openDialog.getAttribute('aria-label') !== 'Flowraa startup animation') {
        const closeBtn = openDialog.querySelector('button[aria-label^="Close"]') as HTMLButtonElement | null;
        if (closeBtn) {
          closeBtn.click();
        } else {
          (openDialog as HTMLElement).click();
        }
        return true;
      }
      const cur = screenRef.current;
      if (cur === 'onboarding') return false;
      if (!MAIN_TABS.includes(cur as MainTab)) {
        setScreen(tabRef.current);
        return true;
      }
      if (tabRef.current !== 'home') {
        setActiveTab('home');
        setScreen('home');
        sendToNative({ type: 'SAVE_UI_STATE', payload: { key: 'active_tab', json: 'home' } });
        return true;
      }
      return false;
    };

    return () => {
      unsub();
      document.removeEventListener('visibilitychange', onVis);
      delete window.__flowraaHandleBack;
    };
  }, []);

  useEffect(() => {
    if (!snapshot) return;
    const root = document.documentElement;
    root.dataset.preset = snapshot.preset;
    root.dataset.mode = snapshot.isDark ? 'dark' : 'light';
    root.dataset.reduceMotion = String(snapshot.device.reduceMotion || snapshot.device.batterySaver);
    root.dataset.lowEnd = String(snapshot.device.lowEndTier || snapshot.device.batterySaver);
    root.style.colorScheme = snapshot.isDark ? 'dark' : 'light';
  }, [snapshot]);

  const selectTab = (tab: MainTab) => {
    setActiveTab(tab);
    setScreen(tab);
    sendToNative({ type: 'SAVE_UI_STATE', payload: { key: 'active_tab', json: tab } });
  };

  const finishIntro = () => {
    if (introDismissedRef.current) return;
    introDismissedRef.current = true;
    setIntroOpen(false);
    sendToNative({ type: 'INTRO_DONE', payload: {} });
  };

  useEffect(() => {
    if (!introOpen) return;
    const timer = window.setTimeout(finishIntro, 1450);
    return () => window.clearTimeout(timer);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [introOpen]);

  if (!snapshot) {
    return (
      <div
        style={{
          minHeight: '100vh',
          background: 'var(--bg-body)',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          color: 'var(--text-secondary)',
          fontSize: 13.5,
        }}
        aria-busy="true"
      >
        {isNativeHost() ? '' : 'Preview requires native FlowraaBridge.'}
      </div>
    );
  }

  const reduceMotion = snapshot.device.reduceMotion || snapshot.device.batterySaver;
  const lowEndTier = snapshot.device.lowEndTier || snapshot.device.batterySaver;
  const accentHex = getComputedStyle(document.documentElement).getPropertyValue('--accent').trim() || 'rebeccapurple';
  const secondaryHex = getComputedStyle(document.documentElement).getPropertyValue('--orb-secondary').trim() || 'white';
  const showBottomNav = !introOpen && snapshot.isOnboardingComplete && MAIN_TABS.includes(screen as MainTab);

  return (
    <Theme theme={neutralTheme} mode={snapshot.isDark ? 'dark' : 'light'}>
      <div className="surface-grain" aria-hidden="true" />
      <div className="top-inset-scrim" aria-hidden="true" />

      {introOpen ? (
        <div
          role="dialog"
          aria-label="Flowraa startup animation"
          style={{
            position: 'fixed',
            inset: 0,
            zIndex: 100,
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            justifyContent: 'center',
            background: 'radial-gradient(circle at 30% 20%, var(--intro-bg-1) 0%, var(--intro-bg-2) 68%)',
          }}
        >
          <Scene3DStage
            kind="intro"
            size={210}
            accentHex={accentHex}
            secondaryHex={secondaryHex}
            paused={isPaused}
            isDark={snapshot.isDark}
            reduceMotion={reduceMotion}
            lowEndTier={lowEndTier}
            onIntroComplete={finishIntro}
          />
          <div style={{ marginTop: 8, fontFamily: 'var(--font-heading)', fontWeight: 800, fontSize: 28, letterSpacing: '-0.03em' }}>
            Flowraa
          </div>
          <div style={{ marginTop: 4, fontSize: 12.5, fontWeight: 600, color: 'var(--text-secondary)' }}>
            Offline planner &amp; focus shield
          </div>
          <div style={{ position: 'absolute', bottom: 'max(28px, var(--inset-bottom))', right: 20 }}>
            <TactileButton variant="soft" onClick={finishIntro}>Skip</TactileButton>
          </div>
        </div>
      ) : (
        <>
          {screen === 'onboarding' && (
            <OnboardingScreen
              snapshot={snapshot}
              onDone={() => {
                setActiveTab('home');
                setScreen('home');
              }}
            />
          )}

          {screen === 'home' && (
            <HomeScreen
              snapshot={snapshot}
              isPaused={isPaused}
              onAddTask={() => {
                setEditingTask(null);
                setTaskInitDate(snapshot.todayDate);
                setScreen('addTask');
              }}
              onEditTask={(t) => {
                setEditingTask(t);
                setTaskInitDate(t.date);
                setScreen('addTask');
              }}
              onAddExpense={() => {
                setEditingExpense(null);
                setScreen('addExpense');
              }}
              onOpenFocus={(id) => {
                setFocusTaskId(id);
                setScreen('focus');
              }}
              onOpenStudyLock={() => setScreen('studyLock')}
            />
          )}

          {screen === 'timetable' && (
            <TimetableScreen
              snapshot={snapshot}
              onAddTask={(date) => {
                setEditingTask(null);
                setTaskInitDate(date);
                setScreen('addTask');
              }}
              onEditTask={(t) => {
                setEditingTask(t);
                setTaskInitDate(t.date);
                setScreen('addTask');
              }}
              onOpenFocus={(id) => {
                setFocusTaskId(id);
                setScreen('focus');
              }}
            />
          )}

          {screen === 'addTask' && (
            <AddEditTaskScreen
              snapshot={snapshot}
              task={editingTask}
              initialDate={taskInitDate}
              onBack={() => setScreen(activeTab)}
            />
          )}

          {screen === 'expenses' && (
            <ExpensesScreen
              snapshot={snapshot}
              onAddExpense={() => {
                setEditingExpense(null);
                setScreen('addExpense');
              }}
              onEditExpense={(e) => {
                setEditingExpense(e);
                setScreen('addExpense');
              }}
            />
          )}

          {screen === 'addExpense' && (
            <AddEditExpenseScreen
              snapshot={snapshot}
              expense={editingExpense}
              onBack={() => setScreen(activeTab)}
            />
          )}

          {screen === 'reports' && <ReportsScreen snapshot={snapshot} />}

          {screen === 'focus' && (
            <StudyFocusScreen
              snapshot={snapshot}
              initialTaskId={focusTaskId}
              isPaused={isPaused}
              onBack={() => setScreen(activeTab)}
            />
          )}

          {screen === 'studyLock' && (
            <StudyLockScreen
              snapshot={snapshot}
              isPaused={isPaused}
              onBack={() => setScreen(activeTab)}
            />
          )}

          {screen === 'settings' && (
            <SettingsScreen
              snapshot={snapshot}
              onOpenStudyLock={() => setScreen('studyLock')}
              onOpenDonation={() => {
                setDonationThankYou(false);
                setScreen('donation');
              }}
            />
          )}

          {screen === 'donation' && (
            <DonationScreen
              snapshot={snapshot}
              thankYou={donationThankYou}
              onBack={() => setScreen('settings')}
            />
          )}

          {showBottomNav && <BottomNav active={activeTab} onSelect={selectTab} />}
        </>
      )}

      <UpdateModal state={snapshot.updateState} currentVersion={snapshot.device.versionName} />

      {celebration && (
        <CelebrationModal
          payload={celebration}
          reduceMotion={reduceMotion}
          onDismiss={() => setCelebration(null)}
        />
      )}

      {toast && (
        <div className="toast-pill" role="status" aria-live="polite">
          {toast}
        </div>
      )}
    </Theme>
  );
};
