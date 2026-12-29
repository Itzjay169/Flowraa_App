export type ThemePresetKey = 'indigo' | 'neutral' | 'matcha' | 'stone' | 'butter';
export type ThemeMode = 'system' | 'light' | 'dark';
export type HapticKind = 'light' | 'medium' | 'heavy' | 'confirm' | 'reject' | 'tick';

export type ScreenName =
  | 'onboarding'
  | 'home'
  | 'timetable'
  | 'expenses'
  | 'reports'
  | 'settings'
  | 'addTask'
  | 'addExpense'
  | 'focus'
  | 'studyLock'
  | 'donation';

export interface SafeAreaInsets {
  top: number;
  right: number;
  bottom: number;
  left: number;
}

export interface DeviceCapabilities {
  reduceMotion: boolean;
  batterySaver: boolean;
  lowEndTier: boolean;
  sdkInt: number;
  versionName: string;
  versionCode: number;
}

export interface TaskItem {
  id: number;
  title: string;
  subject: string | null;
  startTime: string;
  endTime: string;
  date: string;
  repeatType: string;
  repeatDays: string;
  priority: string;
  notificationType: string;
  notes: string;
  status: string;
  enableStudyLock: boolean;
  durationMinutes: number;
  countdown: string;
  isUpcoming: boolean;
  isRunning: boolean;
  isCompleted: boolean;
  isMissed: boolean;
  isSkipped: boolean;
}

export interface ExpenseItem {
  id: number;
  amount: number;
  amountFormatted: string;
  category: string;
  note: string;
  paymentMethod: string;
  date: string;
  time: string;
  createdAt: string;
}

export interface BlockedAppItem {
  id: number;
  packageName: string;
  appName: string;
  isBlocked: boolean;
  category: string;
  icon: string | null;
}

export interface InstalledAppItem {
  packageName: string;
  appName: string;
  isSystemApp: boolean;
  icon: string | null;
}

export interface LockAttemptItem {
  id: number;
  packageName: string;
  appName: string;
  timestamp: string;
  icon: string | null;
}

export interface LockSessionItem {
  id: number;
  taskTitle: string;
  startTime: string;
  plannedMinutes: number;
  actualMinutes: number;
  status: string;
  blockedAttemptsCount: number;
  attemptsLoaded: boolean;
  attempts: LockAttemptItem[];
}

export type UpdateStateInfo =
  | { kind: 'idle' }
  | { kind: 'checking' }
  | { kind: 'upToDate'; currentVersion: string }
  | {
      kind: 'available';
      version: string;
      apkFileName: string;
      sizeMbLabel: string;
      publishedDate: string;
      hasSha256: boolean;
      downloadUrl: string;
    }
  | {
      kind: 'downloading';
      version: string;
      progress: number;
      downloadedMb: string;
      totalMb: string;
    }
  | { kind: 'needsInstallPermission'; version: string }
  | { kind: 'readyToInstall'; version: string }
  | { kind: 'error'; message: string; fallbackUrl: string | null };

export interface AppSnapshot {
  isLoading: boolean;
  isRefreshing: boolean;
  isOnboardingComplete: boolean;
  showLogoIntro: boolean;
  hour: number;
  todayDate: string;
  dateLabel: string;
  greeting: string;
  userName: string;
  userRole: string;
  preset: ThemePresetKey;
  themeMode: ThemeMode;
  isDark: boolean;
  currencySymbol: string;
  currencyCode: string;
  monthlyBudget: number;
  preAlertEnabled: boolean;
  preAlertMinutes: number;
  uiStates: Record<string, string>;
  availableUpdate: {
    version: string;
    sizeMbLabel: string;
    apkFileName: string;
    publishedDate: string;
  } | null;
  updateState: UpdateStateInfo;
  permissions: {
    notification: boolean;
    exactAlarm: boolean;
    usageAccess: boolean;
    overlay: boolean;
    batteryOptimization: boolean;
    restrictedLikely: boolean;
  };
  streak: {
    currentStreak: number;
    bestStreak: number;
    totalStudyHours: number;
  };
  studyLock: {
    masterEnabled: boolean;
    blockedAppsCount: number;
    isActive: boolean;
    isPaused: boolean;
    taskTitle: string;
    remainingSeconds: number;
    blockedAttempts: number;
    durationMinutes: number;
    blockedApps: BlockedAppItem[];
    history: LockSessionItem[];
    installedApps: InstalledAppItem[];
    isLoadingInstalledApps: boolean;
  };
  nextTask: TaskItem | null;
  todayStats: {
    completed: number;
    total: number;
    missed: number;
    completionRate: number;
  };
  expenseStats: {
    todayTotal: number;
    monthTotal: number;
    todayFormatted: string;
    monthFormatted: string;
    topCategory: string;
    dailyAverage: number;
    dailyAverageFormatted: string;
    mostExpensiveDay: string;
    categoryTotals: Record<string, number>;
    dailyTrend: Array<{ date: string; total: number }>;
  };
  todayTasks: TaskItem[];
  timetable: {
    selectedDate: string;
    selectedDateLabel: string;
    tasks: TaskItem[];
  };
  expenses: ExpenseItem[];
  reports: {
    plannedMonth: number;
    completedMonth: number;
    missedMonth: number;
    monthCompletionRatePercent: number;
    hasBudget: boolean;
    budgetRemaining: number;
    budgetRemainingFormatted: string;
    overBudget: boolean;
    spendingInsight: string;
    prevMonthTotal: number;
    monthOverMonthDiff: number;
    monthOverMonthPercent: number;
    weekLabels: string[];
    weekCounts: number[];
  };
  constants: {
    appName: string;
    developerName: string;
    leadDeveloper: string;
    tagline: string;
    companyAbout: string;
    aboutFlowraa: string;
    copyright: string;
    githubRepoUrl: string;
    githubProfileUrl: string;
    instagramUrl: string;
    privacyPolicyUrl: string;
    upiId: string;
    roleSubjects: string[];
    studyLockSubjects: string[];
    expenseCategories: string[];
    paymentMethods: string[];
    currencies: Array<{ code: string; symbol: string }>;
    donationEnabled: boolean;
  };
  device: DeviceCapabilities;
}

export interface CelebrationPayload {
  title: string;
  subtitle: string;
  durationMinutes: number | null;
  blockedAttempts: number | null;
}

export type SystemSettingsTarget =
  | 'notification'
  | 'exactAlarm'
  | 'usageAccess'
  | 'overlay'
  | 'batteryOptimization'
  | 'appInfo';

export type ClientMessage =
  | { type: 'WEB_READY'; payload: { screen: string } }
  | { type: 'HAPTIC'; payload: { kind: HapticKind } }
  | { type: 'REFRESH_ALL'; payload: Record<string, never> }
  | { type: 'INTRO_DONE'; payload: Record<string, never> }
  | { type: 'SAVE_UI_STATE'; payload: { key: string; json: string } }
  | {
      type: 'ONBOARDING_COMPLETE';
      payload: {
        userName: string;
        role: string;
        currencyCode: string;
        monthlyBudget: number | null;
      };
    }
  | { type: 'TASK_ACTION'; payload: { action: 'start' | 'complete' | 'delete'; taskId: number } }
  | {
      type: 'TASK_SAVE';
      payload: {
        id?: number | null;
        title: string;
        subject: string;
        date: string;
        startTime: string;
        endTime: string;
        repeatType: string;
        repeatDays: string;
        priority: string;
        notificationType: string;
        enableStudyLock: boolean;
        notes: string;
        forceOverlap?: boolean;
      };
    }
  | { type: 'TIMETABLE_LOAD'; payload: { date: string } }
  | {
      type: 'EXPENSE_SAVE';
      payload: {
        id?: number | null;
        amount: number;
        category: string;
        paymentMethod: string;
        date: string;
        time: string;
        note: string;
      };
    }
  | { type: 'EXPENSE_DELETE'; payload: { expenseId: number } }
  | { type: 'FOCUS_COMPLETE'; payload: { taskId: number | null; durationMinutes: number } }
  | { type: 'LOCK_SET_MASTER'; payload: { enabled: boolean } }
  | { type: 'LOCK_START'; payload: { title: string; durationMinutes: number } }
  | { type: 'LOCK_END_EARLY'; payload: Record<string, never> }
  | { type: 'LOCK_TOGGLE_APP'; payload: { id: number; isBlocked: boolean } }
  | { type: 'LOCK_ADD_APP'; payload: { packageName: string; appName: string } }
  | { type: 'LOCK_REMOVE_APP'; payload: { id: number } }
  | { type: 'LOCK_RESET_DEFAULTS'; payload: Record<string, never> }
  | { type: 'LOCK_LOAD_INSTALLED_APPS'; payload: Record<string, never> }
  | { type: 'LOCK_LOAD_ATTEMPTS'; payload: { sessionId: number } }
  | { type: 'SETTING_UPDATE'; payload: { key: string; value: string | number | boolean } }
  | { type: 'EXPORT_CSV'; payload: Record<string, never> }
  | { type: 'CLEAR_ALL_DATA'; payload: Record<string, never> }
  | { type: 'UPDATE_CHECK'; payload: Record<string, never> }
  | { type: 'UPDATE_DOWNLOAD'; payload: Record<string, never> }
  | { type: 'UPDATE_INSTALL'; payload: Record<string, never> }
  | { type: 'UPDATE_CANCEL'; payload: Record<string, never> }
  | { type: 'UPDATE_OPEN_BROWSER'; payload: { url?: string } }
  | { type: 'UPDATE_DISMISS'; payload: Record<string, never> }
  | { type: 'OPEN_SYSTEM_SETTINGS'; payload: { target: SystemSettingsTarget } }
  | { type: 'OPEN_URL'; payload: { url: string } }
  | { type: 'COPY_TEXT'; payload: { label: string; text: string } }
  | { type: 'DONATE_UPI'; payload: { amount: number } }
  | { type: 'EXIT_APP'; payload: Record<string, never> }
  | { type: 'LOG_PERF'; payload: { fps?: number; screen?: string; error?: string } };

export type HostMessage =
  | { type: 'STATE_SNAPSHOT'; payload: AppSnapshot }
  | { type: 'INSETS'; payload: SafeAreaInsets }
  | { type: 'LIFECYCLE'; payload: { state: 'active' | 'paused' } }
  | { type: 'TOAST'; payload: { message: string } }
  | { type: 'CELEBRATION'; payload: CelebrationPayload }
  | { type: 'TASK_SAVED'; payload: { message: string } }
  | { type: 'TASK_SAVE_ERROR'; payload: { message: string } }
  | { type: 'TASK_OVERLAP'; payload: { conflicts: Array<{ title: string; time: string }> } }
  | { type: 'EXPENSE_SAVED'; payload: { message: string } }
  | { type: 'EXPENSE_SAVE_ERROR'; payload: { message: string } }
  | { type: 'DONATION_OPENED'; payload: Record<string, never> }
  | { type: 'DEEP_LINK'; payload: { route: string } };
