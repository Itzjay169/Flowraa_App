# Flowraa — Native Kotlin Feature Parity & Migration Audit

**Decision:** `OPTION = A` (Update existing app in-place)
- **Package / Application ID / Namespace (Protected):** `com.flowra.flowra`
- **Target Version:** `versionName = "1.0.0"`, `versionCode = 4` (supersedes Flutter `1.2.0+3`)
- **App Name:** `Flowra` → `Flowraa`
- **Target Stack:** 100% Kotlin, Jetpack Compose + Material 3, Navigation Compose, MVVM (`ViewModel` + `StateFlow`), Hilt, Room (`flowra.db`), `SharedPreferences` (migrating `FlutterSharedPreferences` + keeping `flowra_study_lock_prefs`), `AlarmManager` + `NotificationCompat` + `BroadcastReceiver`s, `java.time`, bundled `res/font` typography, Gradle Kotlin DSL + Version Catalog (`libs.versions.toml`), JDK 17, `minSdk = 26`.

---

## Parity Implementation Checklist (Tick Off Per Phase)

- [x] **Step A:** Complete source audit & `FEATURE_PARITY.md`
- [x] **Step B:** Native Android Kotlin project skeleton & resource/manifest migration (remove Flutter/Dart/iOS)
- [ ] **Step C:** Room data layer, v3 → v4 migration, `FlutterSharedPreferences` import, models, repeat/helper logic, default blocked apps seed
- [ ] **Step D.1:** Onboarding & role selection with role-adaptive categories
- [ ] **Step D.2:** Home dashboard (streak banner, Study Lock shield card, next task card, quick actions, today stats, today's schedule)
- [ ] **Step D.3:** Timetable & Add/Edit Task with time-collision detection & 30-day recurring task generation
- [ ] **Step D.4:** Exact reminders (`AlarmManager`, 4 channels, `fullScreenIntent`, 5/10/15m pre-alerts, background actions `Start Now` / `Snooze 10m` / `Done`, boot/timezone/time/locale/package-replaced rescheduling, DND guidance)
- [ ] **Step D.5:** Focus / Pomodoro timer (presets, custom dialog, circular dial, task linking + auto-complete, early completion, haptics, rotating quotes, celebration dialog)
- [ ] **Step D.6:** Expenses & Budgets (stat cards, budget progress bar, pie & 30-day trend charts, top stats, Day/Week/Month grouping, search, category chips, add/edit/delete, 80% & 100% alerts)
- [ ] **Step D.7:** Reports (Schedule & Money tabs, stat grids, weekly study bar chart, category breakdown bar chart, MoM comparison, spending insight)
- [ ] **Step D.8:** Study Lock (status/blocked/history tabs, direct Kotlin manager calls replacing `MethodChannel`, foreground service + accessibility service + overlay activity, blocked-apps picker/toggle/delete, 6 permission checks + restricted settings guide, session history + attempt logs)
- [ ] **Step D.9:** Settings (all options, CSV export via MediaStore/SAF, Clear All Data wipe, `BuildConfig.VERSION_NAME`)
- [ ] **Step D.10:** Donation & About Developer screen (presets, custom amount, UPI chooser, copy UPI ID, GitHub & Instagram links, Vexora Technology card, footer)
- [ ] **Step D.11:** AppFooter (5 tabs), Light/Dark/System modes, 5 Astryx palettes, animations, haptics, bundled offline fonts
- [ ] **Step E:** Gradle CI workflow, Gradle release scripts, JUnit + Compose UI tests, rewritten `README.md`, updated `CHANGELOG.md`, `releases/releases.json`, `.env.example`, final `"Flowra(?!a)"` audit

---

## 1. Screens, Dialogs, Settings, Notifications, Permissions & Background Behaviour

### 1.1 App Entry, Shell & Navigation
| Component | Dart Source | Native Behaviour & Parity Specification |
|---|---|---|
| Entry & Startup | `lib/main.dart` (`main`, `FlowraApp`, `_FlowraAppState`) | Lock orientation to portrait (`portraitUp`/`portraitDown`). Initialize `AppVersionService` (`BuildConfig`), `SettingsService` (including first-launch `FlutterSharedPreferences` import), Notification channels, load settings, reschedule all future alarms/notifications, handle notification tap & deep-link payloads. |
| Routes | `lib/main.dart` (L188–206) | Routes: `/main` (`MainShell`), `/onboarding` (`OnboardingScreen`), `/add-task`, `/add-expense`, `/focus`, `/study-lock`. Start destination: `/main` if `onboarding_complete == true`, else `/onboarding`. |
| Bottom Navigation (`AppFooter`) | `lib/main.dart` (`MainShell`), `lib/widgets/app_footer.dart` | 5 fixed tabs (`height: 60dp` + bottom nav inset, `1dp` top hairline border, `bgSurface`, pill indicator `accentMuted`):<br>1. `Home` (`HomeOutlined` / `HomeRounded`, tooltip `Home Dashboard`)<br>2. `Timetable` (`CalendarMonthOutlined` / `CalendarMonthRounded`, tooltip `Timetable & Tasks`)<br>3. `Expenses` (`AccountBalanceWalletOutlined` / `AccountBalanceWalletRounded`, tooltip `Expenses & Budget`)<br>4. `Reports` (`BarChartOutlined` / `BarChartRounded`, tooltip `Reports & Analytics`)<br>5. `Settings` (`SettingsOutlined` / `SettingsRounded`, tooltip `Settings & Notifications`) |

### 1.2 Screens & Dialogs
| Screen / Dialog | Dart Source | Exact Controls, Flows & Dialogs |
|---|---|---|
| **OnboardingScreen** & **`_SetupSheet`** | `lib/screens/onboarding_screen.dart` | • Top bar: `100% Offline` `AstryxBadge` (success, pulsing status dot) + `Skip` text button (opens setup sheet immediately).<br>• 3 horizontal pager pages:<br>  1. `Plan your day` (`CalendarMonthRounded`, `#6366F1`): *"Create a daily and weekly timetable.\nStay organized and never miss an important task."*<br>  2. `Get reminders even in silent mode` (`NotificationsActiveRounded`, `#3B82F6`): *"Strong notifications that work on silent.\nNever forget an important task or meeting."*<br>  3. `Track where your money goes` (`AccountBalanceWalletRounded`, `#10B981`): *"Log daily expenses and understand spending.\nSet budgets and save smarter."*<br>• Animated indicator dots (`8dp` → `24dp` pill) + FAB (`ArrowForward` → `Check` on page 3).<br>• `Quick Setup` bottom sheet: drag handle; `Your Name (optional)` (`e.g. Alex`, capitalized words); `I am a...` role chips (`Student` [default], `Working Professional`, `Other`); `Currency` dropdown (`INR`, `USD`, `EUR`, `GBP`, `JPY`, `AUD`, `CAD`); `Monthly Budget (optional)` (`e.g. 5000`, numeric, currency prefix); `Get Started` button → requests Notification + Exact Alarm permissions, saves currency, budget (if > 0), name (if non-empty), role, `onboarding_complete = true`, replaces backstack with `/main`. |
| **HomeScreen** | `lib/screens/home_screen.dart` | • Pull-to-refresh + 30s periodic refresh timer.<br>• Collapsible `SliverAppBar` (`112dp`): uppercase date (`d MMM yyyy`), `Offline` pulsing green badge, greeting (`Good morning`/`Good afternoon`/`Good evening` + `, <name> 👋`).<br>• `PermissionBanner` (Notification & Exact Alarm warnings with `Enable` / `Fix` actions + reschedule on grant).<br>• **Streak Banner**: `$streak Day Study Streak! 🔥` (`Best: $best days • X.Xh studied`, badge `Xh`) or `Ignite Your Study Streak` (`Complete your scheduled tasks to build consistency`).<br>• **Study Lock Card**: Active (`Study Lock Active`, pulsing red dot, `Blocking distractions for: <title>`, live `mm:ss` countdown) or Idle (`Study Lock Distraction Shield`, `Block social apps & stay focused during study sessions`, `Manage →`); badges `Shield Active` / `Shield Paused` & `<N> apps locked`; taps to `StudyLockScreen`.<br>• **Next Task Card**: If null → `All caught up!` / `No upcoming tasks for now`; else `LIVE NOW` (pulsing dot) or `NEXT UP` + `DateTimeHelper.getCountdown`, title, `startTime – endTime`, subject badge, `Start Now` / `Mark Complete` button + Focus icon button (`StudyFocusScreen`).<br>• **Quick Actions** (4 tiles): `Add Task`, `Focus Timer`, `Study Lock`, `Add Expense`.<br>• **Today Stats** (2 `StatCard`s): `Tasks Done` (`completed/total`, `X% complete`) & `Today's Spend` (compact amount, `Month: ...`).<br>• **Today's Schedule**: `TaskCard` list (tap → edit, timer → Focus Mode, play → `startTask`, check → `completeTask`) or `EmptyState` (`No tasks today`, `Tap + to add your first study session`, `Add Task`). |
| **TimetableScreen** | `lib/screens/timetable_screen.dart` | • AppBar `Timetable` + `Pick Date` (`DatePicker`, ±365 days) + `Go to Today`.<br>• `PermissionBanner`.<br>• Week strip (`Mon`–`Sun` of `_selectedDate` week; selected filled `accent`, today `accentMuted` with border).<br>• Date header (`Today` or `d MMM yyyy`) + completion badge (`$completed/$total done ($percent%)`).<br>• Subject filter chips (`All` + `AppConstants.taskSubjects`) using `ScrollingButtonLabel` (auto-marquee + horizontal scroll, `maxWidth = 105dp`).<br>• Task list with pull-to-refresh, swipe-to-delete (`Dismissible` red delete background + `Delete Task` confirmation dialog `Delete "<title>"?`), `TaskCard` actions.<br>• Empty states: `No tasks` (`No study sessions scheduled for this day` + `Add Task`) and `No <subject> tasks` (`No study sessions found under this subject filter` + `Show All`).<br>• FAB `+` → opens `AddEditTaskScreen` prefilled for `_selectedDate` and `now .. now+1h`. |
| **AddEditTaskScreen** | `lib/screens/add_edit_task_screen.dart` | • AppBar `Add Task` / `Edit Task` + Delete icon (confirm dialog `Delete Task`: `Are you sure you want to delete this task?`).<br>• Fields:<br>  - `Task Title` (required, `Title is required`)<br>  - `Category` dropdown (role-adapted order via `getTaskSubjectsForRole(role)`, defaulting to first role subject on new task)<br>  - `Enable Study Lock when task starts` card/switch (visible only when `studyLockSubjects` contains `_subject`: `Study`, `Class`, `Assignment`, `Revision`, `Exam Prep`)<br>  - `Date` picker (±365 days)<br>  - `Start Time` & `End Time` pickers (validated: `endDt <= startDt` → snackbar `'End time must be after start time'`)<br>  - `Repeat` dropdown (`Once`, `Daily`, `Weekdays`, `Weekly`, `Custom`) + `Mon`–`Sun` `FilterChip`s (`1..7`) when `Custom`<br>  - `Priority` dropdown (`Normal`, `Important`, `Critical`)<br>  - `Notification Type` dropdown (`Silent popup`, `Sound + vibration`, `Alarm-style reminder`)<br>  - `Notes (optional)` multiline input<br>• On save: checks `checkOverlaps(task)` → if non-empty, shows `Time Overlap` dialog listing overlapping tasks (`Cancel` / `Save Anyway`). Requests Notification permission if type != `Silent popup` and Exact Alarm permission if type == `Alarm-style reminder`. Saves task; if new & `repeatType != 'Once'`, generates individual `'Once'` instances for 30 days ahead (`generateRecurringInstances(task, 30)`). Snackbar `'Task added'` / `'Task updated'`. |
| **StudyFocusScreen** | `lib/screens/study_focus_screen.dart` | • AppBar `Focus Mode` + `Reset Timer` button (`mediumImpact` haptic).<br>• `Focusing on task (optional)` dropdown (`General Focus Session` + non-completed/non-skipped today tasks; disabled while running).<br>• Dial card (`176dp` circular progress `8dp` stroke, `mm:ss`, `FOCUSING` pulsing badge or `READY`, rotating quote from 5 motivational quotes).<br>• Preset chips: `25m Study`, `45m Study`, `60m Study`, `5m Break`, `15m Break`, plus `Custom` / `<N>m Custom` chip opening **`Custom Focus Timer` dialog** (digits only, validation `1..720`, quick chips `10m, 20m, 30m, 90m, 120m`, `Cancel` / `Set Timer`).<br>• Controls: `Start Focus` / `Pause` (`lightImpact`) + early completion checkmark button (shown when running or `_remainingSeconds < totalSeconds`).<br>• Completion (`_onSessionComplete`): `heavyImpact` haptic, marks linked task completed (`completeTask`), opens `CelebrationDialog` (`Session Completed! 🎉`), pops screen on confirm. |
| **StudyLockScreen** | `lib/screens/study_lock_screen.dart` | • Lifecycle observer re-checks permissions & syncs lock status on `ON_RESUME`.<br>• AppBar `Study Lock` + `Refresh Status` + `AstryxSegmentedControl` (`Status`, `Blocked`, `History`).<br>• **Status tab**:<br>  1. `Study Lock Shield` master toggle card (`Active — Distraction blocker ready` / `Disabled — Tasks will not block apps`; turning off stops active lock early).<br>  2. Enforcement mode banner: `Full Distraction Blocker Mode` (when `(usageAccess && overlay) || accessibility`) vs `Self-Discipline / Focus Timer Mode`.<br>  3. Active lock card (when active): `BLOCKING ACTIVE` / `SELF-DISCIPLINE` pulsing badge, `<N>m Session`, title, `156dp` circular countdown (`mm:ss`, `REMAINING`), `Blocked App Attempts: <N>` / `Self-Discipline Mode: Focus timer active`, `End Study Session Early` destructive button → confirm dialog (`End Study Session Early?` with `Keep Focusing` / `End Session`).<br>  4. Collapsible `Seeing "App was denied access"?` banner (when `!isFullBlockerReady`) with 4 numbered Android 13+ steps, manufacturer note, and `Open Flowraa App Info` button.<br>  5. `100% Offline & Private` teal privacy banner.<br>  6. `Permission Health Status`: 6 rows (`Notifications`, `Exact Alarms`, `Usage Access (Primary Detector)`, `Accessibility Service (Fast Redirect)`, `Display Over Other Apps`, `Battery Optimization Exemption`) showing `Allowed` badge or `Enable` button.<br>• **Blocked tab**: Search bar (`Search blocked apps...`), `Add App` button → **`Select App to Block` bottom sheet** (queries launchable apps excluding already-added packages, searchable, `+` adds to `blocked_apps`), `<X> of <Y> blocked` badge, per-app card with switch + delete button.<br>• **History tab**: `EmptyState` (`No Study Lock Sessions Yet`) or list of up to 50 sessions (`taskTitle`, status badge `Completed`/`Skipped`/`Missed`/`Ended Early`/`Active`, `MMM d, yyyy • h:mm a`, badges `Planned: Xm`, `Focused: Xm`, `Blocked: N`). *(Note: `study_lock_attempts` rows can also be inspected from history details or recorded per attempt.)*<br>• FAB `Start Study Lock` (when `!isLockActive && masterEnabled`) → **`Start Study Lock` bottom sheet** (`Deep Focus Session` title, duration chips `15m, 25m, 45m, 60m, 90m`, Self-Discipline banner if not ready, `Start Distraction Blocker` / `Start Focus Session (Self-Discipline)` button). |
| **StudyLockOverlayActivity** | `android/.../StudyLockOverlayActivity.kt` | Full-screen activity (`showWhenLocked`, `turnScreenOn`, `KEEP_SCREEN_ON`, `#0A0E1A` background, back button redirects to Launcher Home): `🔒`, `Study Mode Active`, task title, `#1E1B4B` card with `TIME REMAINING`, `mm:ss` monospace, `🛡️ Blocked Distraction Attempts: <N>`, rotating motivational quote (5 quotes), `Return to Flowraa` button, `Go to Home Screen` button, `End Study Session Early` button → `End Study Session?` confirmation dialog (`End Session` / `Keep Focusing`). |
| **ExpensesScreen** | `lib/screens/expenses_screen.dart` | • AppBar `Expenses`, pull-to-refresh.<br>• Top StatCards: `Today` & `This Month`.<br>• `BudgetProgressBar` (if `monthlyBudget > 0`) with 80% warning tick.<br>• `By Category` Donut PieChart (`fl_chart` `PieChart`, percentage labels, top 6 legend) if `categoryTotals.isNotEmpty`.<br>• `Last 30 Days Trend` curved area LineChart with touch tooltip if `dailyTrend.isNotEmpty`.<br>• `Top Category` & `Most Expensive Day` info tiles.<br>• `Expenses` section header + `Day / Week / Month` `AstryxSegmentedControl`.<br>• Search bar (`Search expenses...` + clear button) + horizontal category chips (`All` + 8 categories).<br>• Grouped expense list (group header + total badge + `ExpenseCard`s with edit tap & delete dialog `Delete Expense` -> `Delete this <category> expense?`).<br>• Empty states: `No expenses yet` / `No matching expenses` (`Clear Filter`).<br>• FAB `+` → `AddEditExpenseScreen`. |
| **AddEditExpenseScreen** | `lib/screens/add_edit_expense_screen.dart` | • AppBar `Add Expense` / `Edit Expense` + Delete icon (confirm dialog `Delete Expense` / `Are you sure?`).<br>• `Amount` decimal input with currency prefix (validated > 0, auto-focused when adding).<br>• `Category` `ChoiceChip` wrap (`Food`, `Travel`, `College`, `Recharge / Internet`, `Shopping`, `Entertainment`, `Health`, `Other`).<br>• `Payment Method` dropdown (`Cash`, `UPI`, `Card`, `Other`).<br>• `Date` (`now - 365d` to `now`) & `Time` pickers.<br>• `Note (optional)` text field.<br>• `Save Expense` / `Update Expense` button → saves, checks 80%/100% category & overall budget alerts, pops with `'Expense added'` / `'Expense updated'`. |
| **ReportsScreen** | `lib/screens/reports_screen.dart` | • AppBar `Reports` + `AstryxSegmentedControl` (`Schedule`, `Money`) synced with pager.<br>• **Schedule tab**: 6 `StatCard`s (`Planned`, `Completed`, `Missed`, `Completion Rate`, `Current Streak` + `Best: X days`, `Study Hours`), `This Week` 7-day (`M..S`) bar chart (today highlighted), `Today's Summary` card (`Tasks planned`, `Completed`, `Missed`, `Completion rate`).<br>• **Money tab**: `Monthly Total`, `Daily Average`, `Top Category`, conditional `Budget Left` (`Over budget!` if < 0), `Category Breakdown` bar chart (6-char truncated labels + tooltip), conditional MoM comparison banner (`Spending is up/down X% vs last month`), conditional `Spending Insight` banner. |
| **SettingsScreen** | `lib/screens/settings_screen.dart` | • **Notifications**: `Notification Permission`, `Exact Alarm Permission`, `Pre-alert before tasks` switch + `Pre-alert time` dropdown (`5, 10, 15 minutes before`), collapsible `Silent / Do Not Disturb Tip` banner.<br>• **Distraction Blocker**: `Study Lock` → `StudyLockScreen`.<br>• **Profile**: `Name` dialog, `Role` dialog (`Student`, `Working Professional`, `Other`).<br>• **Appearance**: `Theme` dialog (`System Default`, `Light Mode`, `Dark Mode`), `Astryx Design Palette` horizontal swatch selector (5 presets + active badge).<br>• **Budget & Currency**: `Currency` dialog (7 currencies), `Monthly Budget` dialog (`Clear` / `Save`).<br>• **Data**: `Export Expenses as CSV` (MediaStore/SAF export + snackbar), `Clear All Data` (confirmation dialog `Delete Everything` → clears DB, re-seeds default blocked apps, refreshes UI).<br>• **About**: `About the Developer` → `DonationScreen`, `About Flowraa` → dialog (Vexora logo, `Flowraa`, `By Vexora Technology`, version badge from `BuildConfig.VERSION_NAME`, description, `Crafted by Vexora Technology for students`, `Lead Developer: Jay`, 4 bullet points, copyright, `GitHub` & `Close`). |
| **DonationScreen** | `lib/screens/donation_screen.dart` | • AppBar `About the Developer`.<br>• Developer & Company card: Vexora logo (`vexora_logo.png`), `Vexora Technology`, `Lead Developer • Vexora Technology\nMade by Vexora Technology to help students`, `GitHub` & `Instagram` external links.<br>• Support card: `Support Flowraa`, description, presets (`₹10`, `₹20`, `₹50`, `₹100`), `Custom amount` input, `Donate ₹X` / `Select an Amount` (long-press also copies UPI ID), `Copy UPI ID: jaykishandas30@oksbi` button, disclaimer, UPI URI chooser (`upi://pay?pa=...&pn=Flowraa%20Developer&am=...&cu=INR&tn=Flowraa%20Donation`), conditional `Thank you for your support! 🙏` banner.<br>• `About Vexora Technology` card with tagline & badge.<br>• Footer: `Flowraa • Version <BuildConfig.VERSION_NAME>`, copyright, `Made with ❤️ in India`, italic support text. |
| **CelebrationDialog** | `lib/widgets/celebration_dialog.dart` | Heavy haptic impact, 40-particle confetti animation (`1400ms`, disabled when reduced motion enabled), `SESSION COMPLETE` badge, trophy icon, title, subtitle, `Focused Time` (`Xm`) and optional `Distractions Blocked` metrics card, `Awesome!` button. |

### 1.3 Notifications, Actions, Permissions & Background Behaviour
| Item | Source | Exact Specification |
|---|---|---|
| **Notification Channels (4)** | `lib/services/notification_service.dart`, `lib/utils/constants.dart`, `StudyLockService.kt` | 1. `study_alerts_v2` (`Task Alerts & Reminders`): `IMPORTANCE_HIGH`/`MAX`, sound, vibration `[0, 500, 200, 500]`, lights, badge.<br>2. `task_alarm_alerts_v2` (`Task Alarms (High Priority)`): `IMPORTANCE_HIGH`/`MAX`, alarm `AudioAttributes.USAGE_ALARM`, vibration `[0, 1000, 500, 1000, 500, 1000]`, lights, badge.<br>3. `study_lock_prompt_v1` (`Study Lock Start Prompt`): `IMPORTANCE_HIGH`/`MAX`, alarm `AudioAttributes.USAGE_ALARM`, vibration `[0, 1000, 500, 1000, 500, 1000]`, lights, badge.<br>4. `study_lock_active_v1` (`Study Lock Active Session`): `IMPORTANCE_LOW`, no sound, no vibration, no badge. |
| **Notification IDs** | `lib/services/notification_service.dart`, `StudyLockService.kt` | • Task / Snooze: `taskId`<br>• Pre-alert: `taskId + 100_000`<br>• Budget warning: `category.hashCode() + 200_000` (with stable deterministic hash in Kotlin)<br>• Study Lock active service: `8881`; Study Lock completed: `8882` |
| **Scheduling & Delivery** | `lib/services/notification_service.dart` | Uses `AlarmManager.setExactAndAllowWhileIdle` (fallback `setAndAllowWhileIdle` if exact alarm permission unavailable). `Silent popup` uses low-importance silent notification (`VISIBILITY_PRIVATE`). `Alarm-style reminder` and `enableStudyLock` set `fullScreenIntent` + `CATEGORY_ALARM` + `VISIBILITY_PUBLIC`. |
| **Notification Actions (Background-Capable)** | `lib/services/notification_service.dart`, `lib/main.dart`, `StudyLockActionReceiver.kt` | • Normal task actions:<br>  - `start_now` (`▶ Start Now`): updates task status to `Running` in Room without forcing UI open (or opens focus screen on body tap).<br>  - `snooze_10` (`⏰ Snooze 10m`): cancels current notification and schedules snoozed reminder (`📚 Snoozed Reminder`) at `now + 10 min` purely in `BroadcastReceiver`.<br>  - `done` (`✓ Done`): updates task status to `Completed` in Room and cancels notification/pre-alert purely in `BroadcastReceiver`.<br>• Study-lock prompt actions:<br>  - `accept_study_lock` (`🔒 Accept & Start Study Lock`): marks task `Running`, starts Study Lock session & inserts `study_lock_sessions` row (`active`), launches foreground service.<br>  - `reject_study_lock` (`✕ Reject / Skip Lock`): cancels notification and inserts `study_lock_sessions` row (`skipped`).<br>• Active Study Lock service action:<br>  - `End Session` (`com.flowra.flowra.ACTION_END_STUDY_LOCK`): stops lock (`ended_early`), updates Room session record, stops foreground service.<br>• Tap body: `studylock:<id>` → opens Study Lock screen; `task:<id>` → opens Focus Mode for task. |
| **Permission Flows** | `MainActivity.kt`, `StudyLockScreen`, `SettingsScreen`, `HomeScreen` | 1. `POST_NOTIFICATIONS` (runtime permission on API 33+, app notification settings fallback)<br>2. `SCHEDULE_EXACT_ALARM` / `USE_EXACT_ALARM` (`ACTION_REQUEST_SCHEDULE_EXACT_ALARM`)<br>3. `PACKAGE_USAGE_STATS` (`AppOpsManager.OPSTR_GET_USAGE_STATS` → `ACTION_USAGE_ACCESS_SETTINGS`)<br>4. `BIND_ACCESSIBILITY_SERVICE` (`Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` → `ACTION_ACCESSIBILITY_SETTINGS`)<br>5. `SYSTEM_ALERT_WINDOW` (`Settings.canDrawOverlays` → `ACTION_MANAGE_OVERLAY_PERMISSION`)<br>6. `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (`PowerManager.isIgnoringBatteryOptimizations` → `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`)<br>7. `openAppInfoSettings` (`ACTION_APPLICATION_DETAILS_SETTINGS`) + `isRestrictedSettingsLikely` (`API >= 33`) |
| **Background & Boot Behaviours** | `AndroidManifest.xml`, `StudyLockService.kt`, `StudyLockAccessibilityService.kt`, `StudyLockBootReceiver.kt` | • `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `QUICKBOOT_POWERON`, `com.htc.intent.action.QUICKBOOT_POWERON`, `TIMEZONE_CHANGED`, `TIME_SET`, `LOCALE_CHANGED`: mark overdue tasks `Missed`, reschedule all future `Upcoming`/`Running` task alarms + pre-alerts, and restore active Study Lock session if unexpired (or stop & mark `completed` in Room if expired).<br>• `StudyLockService`: foreground `specialUse` service polling `UsageStatsManager` every `500ms` (2.5s window), updating persistent notification every 15s, launching `StudyLockOverlayActivity` on blocked app detection, firing completion notification at 0s.<br>• `StudyLockAccessibilityService`: `TYPE_WINDOW_STATE_CHANGED` event interceptor (800ms throttle), `GLOBAL_ACTION_HOME`, records blocked attempt, delays 150ms then opens `StudyLockOverlayActivity`. |

---

## 2. Database Schema, Migrations & Settings Keys

### 2.1 SQLite / Room Database (`flowra.db`)
- **Database File Name (Protected):** `flowra.db` (plus one-time copy from legacy `timecash.db` if `flowra.db` does not exist and `timecash.db` exists, matching `DatabaseService._initDb()`).
- **Flutter SQLite Version:** `3` (v1→v2 added `expenses.time`; v2→v3 added `tasks.enable_study_lock` + Study Lock tables & indexes + seeded default blocked apps).
- **Native Room Version:** `4` with `Migration(3, 4)` preserving all existing v3 rows and normalizing table/index DDL to satisfy Room's strict `TableInfo` schema verification (specifically `NOT NULL` primary keys and explicit unique index `index_blocked_apps_package_name` vs sqflite's inline `UNIQUE`, plus `onCreate` callback seeding the 10 default blocked apps).

| Table | Columns (Name, Type, Nullability, Default, Constraints) | Indexes |
|---|---|---|
| `tasks` | `id` INTEGER PK AUTOINCREMENT<br>`title` TEXT NOT NULL<br>`subject` TEXT<br>`start_time` TEXT NOT NULL<br>`end_time` TEXT NOT NULL<br>`date` TEXT NOT NULL (`yyyy-MM-dd`)<br>`repeat_type` TEXT NOT NULL DEFAULT `'Once'`<br>`repeat_days` TEXT (comma-separated `1..7`)<br>`priority` TEXT NOT NULL DEFAULT `'Normal'`<br>`notification_type` TEXT NOT NULL DEFAULT `'Sound + vibration'`<br>`notes` TEXT<br>`status` TEXT NOT NULL DEFAULT `'Upcoming'`<br>`created_at` TEXT NOT NULL<br>`updated_at` TEXT NOT NULL<br>`enable_study_lock` INTEGER NOT NULL DEFAULT `0` | `idx_tasks_date` on `(date)`<br>`idx_tasks_status` on `(status)` |
| `expenses` | `id` INTEGER PK AUTOINCREMENT<br>`amount` REAL NOT NULL<br>`category` TEXT NOT NULL<br>`note` TEXT<br>`payment_method` TEXT<br>`date` TEXT NOT NULL (`yyyy-MM-dd`)<br>`time` TEXT (`HH:mm`, added in v2)<br>`created_at` TEXT NOT NULL<br>`updated_at` TEXT NOT NULL | `idx_expenses_date` on `(date)`<br>`idx_expenses_category` on `(category)` |
| `budgets` | `id` INTEGER PK AUTOINCREMENT<br>`category` TEXT NOT NULL<br>`monthly_limit` REAL NOT NULL<br>`month` TEXT NOT NULL (`yyyy-MM`) | `idx_budgets_month` on `(month)`<br>`idx_budgets_cat_month` UNIQUE on `(category, month)` |
| `settings` | `key` TEXT PK<br>`value` TEXT | Primary key on `key` |
| `blocked_apps` | `id` INTEGER PK AUTOINCREMENT<br>`package_name` TEXT NOT NULL UNIQUE<br>`app_name` TEXT NOT NULL<br>`is_blocked` INTEGER NOT NULL DEFAULT `1`<br>`category` TEXT<br>`created_at` TEXT NOT NULL | `idx_blocked_apps_pkg` on `(package_name)` (unique via column/index) |
| `study_lock_sessions` | `id` INTEGER PK AUTOINCREMENT<br>`task_id` INTEGER<br>`task_title` TEXT NOT NULL<br>`start_time` TEXT NOT NULL<br>`end_time` TEXT<br>`planned_duration_minutes` INTEGER NOT NULL<br>`actual_duration_minutes` INTEGER NOT NULL DEFAULT `0`<br>`status` TEXT NOT NULL (`active`, `completed`, `ended_early`, `skipped`, `missed`)<br>`blocked_attempts_count` INTEGER NOT NULL DEFAULT `0`<br>`created_at` TEXT NOT NULL | `idx_lock_sessions_task_id` on `(task_id)`<br>`idx_lock_sessions_status` on `(status)` |
| `study_lock_attempts` | `id` INTEGER PK AUTOINCREMENT<br>`session_id` INTEGER<br>`package_name` TEXT NOT NULL<br>`app_name` TEXT<br>`timestamp` TEXT NOT NULL | — |

### 2.2 Default Seeded `blocked_apps` (10 apps, `is_blocked = 1`)
1. `com.google.android.youtube` — `YouTube` (`Entertainment`)
2. `com.instagram.android` — `Instagram` (`Social`)
3. `com.facebook.katana` — `Facebook` (`Social`)
4. `com.whatsapp` — `WhatsApp` (`Communication`)
5. `com.snapchat.android` — `Snapchat` (`Social`)
6. `org.telegram.messenger` — `Telegram` (`Communication`)
7. `com.twitter.android` — `X / Twitter` (`Social`)
8. `com.reddit.frontpage` — `Reddit` (`Social`)
9. `com.netflix.mediaclient` — `Netflix` (`Entertainment`)
10. `com.discord` — `Discord` (`Social`)

### 2.3 Settings Keys (All Protected)
- **Flutter `FlutterSharedPreferences`** (`keys` prefixed `"flutter."` on Android):
  - `onboarding_complete` (Boolean, default `false`)
  - `currency_symbol` (String, default `"₹"`)
  - `currency_code` (String, default `"INR"`)
  - `monthly_budget` (Double — note Flutter `shared_preferences_android` stores doubles as String `"VGhpcyBpcyB0aGUgcHJlZml4IGZvciBhIGRvdWJsZS4<value>"`; migration must decode this prefix! Default `0.0`)
  - `theme_mode` (String: `"system"`, `"light"`, `"dark"`, default `"system"`)
  - `astryx_theme_preset` (String: `"indigo"`, `"neutral"`, `"matcha"`, `"stone"`, `"butter"`, default `"indigo"`)
  - `pre_alert_enabled` (Boolean, default `false`)
  - `pre_alert_minutes` (Int, default `5`; options `5`, `10`, `15`)
  - `show_next_task_notif` (Boolean, default `false` — stored in service/provider)
  - `user_name` (String, default `""`)
  - `user_role` (String: `"Student"`, `"Working Professional"`, `"Other"`, default `"Student"`)
  - `study_lock_master_enabled` (Boolean, default `true`)
- **Native Study Lock SharedPreferences** (`"flowra_study_lock_prefs"`):
  - `key_is_active` (Boolean)
  - `key_task_id` (Int)
  - `key_task_title` (String)
  - `key_start_time` (Long)
  - `key_end_time` (Long)
  - `key_duration_minutes` (Int)
  - `key_blocked_packages` (StringSet)
  - `key_blocked_attempts` (Int)

---

## 3. `MethodChannel` Inventory (`MainActivity.kt` & `StudyLockNativeService.dart`)

Channel: `'com.flowra.flowra/study_lock'` (to be replaced with direct Kotlin calls to `StudyLockManager` / `StudyLockPermissionsHelper` / `AppQueryHelper` + `StateFlow` / `SharedFlow`).

| Direction | Method Name | Arguments | Return / Effect | Dart Caller |
|---|---|---|---|---|
| Dart → Kotlin | `checkPermissions` | — | `Map<String, Boolean>`: `notification`, `exactAlarm`, `usageAccess`, `accessibility`, `overlay`, `batteryOptimization` | `StudyLockNativeService.checkPermissions()` → `StudyLockProvider` |
| Dart → Kotlin | `requestUsageAccess` | — | Opens `ACTION_USAGE_ACCESS_SETTINGS` (fallback `ACTION_SETTINGS`) | `StudyLockNativeService.requestUsageAccess()` → `StudyLockProvider` |
| Dart → Kotlin | `requestAccessibility` | — | Opens `ACTION_ACCESSIBILITY_SETTINGS` | `StudyLockNativeService.requestAccessibility()` → `StudyLockProvider` |
| Dart → Kotlin | `requestOverlayPermission` | — | Opens `ACTION_MANAGE_OVERLAY_PERMISSION` (`package:<pkg>`) | `StudyLockNativeService.requestOverlayPermission()` → `StudyLockProvider` |
| Dart → Kotlin | `requestExactAlarmPermission` | — | Opens `ACTION_REQUEST_SCHEDULE_EXACT_ALARM` (`package:<pkg>`) on API 31+ | `StudyLockNativeService.requestExactAlarmPermission()` → `StudyLockProvider` |
| Dart → Kotlin | `requestIgnoreBatteryOptimizations` | — | Opens `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | `StudyLockNativeService.requestIgnoreBatteryOptimizations()` → `StudyLockProvider` |
| Dart → Kotlin | `openAppInfoSettings` | — | Opens `ACTION_APPLICATION_DETAILS_SETTINGS` | `StudyLockNativeService.openAppInfoSettings()` → `StudyLockProvider` |
| Dart → Kotlin | `isRestrictedSettingsLikely` | — | `Boolean` (`Build.VERSION.SDK_INT >= TIRAMISU`) | `StudyLockNativeService.isRestrictedSettingsLikely()` → `StudyLockProvider` |
| Dart → Kotlin | `getInstalledApps` | — | Sorted `List<Map>` (`packageName`, `appName`, `isSystemApp`) | `StudyLockNativeService.getInstalledApps()` → `StudyLockProvider.loadInstalledApps()` |
| Dart → Kotlin | `startStudyLock` | `taskId`, `taskTitle`, `durationMinutes`, `blockedPackages` | Calls `StudyLockManager.startLock(...)`, returns status map | `StudyLockNativeService.startStudyLock(...)` → `StudyLockProvider.startStudyLock()` |
| Dart → Kotlin | `stopStudyLock` | `endedEarly` | Calls `StudyLockManager.stopLock(...)`, returns `true` | `StudyLockNativeService.stopStudyLock(...)` → `StudyLockProvider.stopStudyLock()` |
| Dart → Kotlin | `getStudyLockStatus` | — | `StudyLockManager.getStatusMap()` | `StudyLockNativeService.getStudyLockStatus()` → `StudyLockProvider.syncNativeStatus()` |
| Dart → Kotlin | `updateBlockedPackages` | `packages` | Calls `StudyLockManager.updateBlockedPackages(...)` | `StudyLockNativeService.updateBlockedPackages(...)` → `StudyLockProvider` |
| Kotlin → Dart | `onSessionStateChanged` | `statusMap` | Updates active lock timer & triggers history reload | `StudyLockNativeService` callback → `StudyLockProvider._handleNativeStateChange` |
| Kotlin → Dart | `onBlockedAttempt` | `packageName`, `appName`, `timestamp` | Increments counter & writes `study_lock_attempts` row | `StudyLockNativeService` callback → `StudyLockProvider._handleNativeAttempt` |
| Local Broadcast | `${packageName}.STUDY_LOCK_STATE_CHANGED` | `status`, `task_id`, `task_title`, `duration_minutes`, `elapsed_seconds`, `blocked_attempts` | Emitted by `StudyLockActionReceiver` & `StudyLockManager.stopLock` | Native Room updates in Kotlin should run directly alongside/inside `StudyLockManager` & `StudyLockActionReceiver` |

---

## 4. Astryx Design System Specification (`astryx_tokens.dart`, `astryx_components.dart`, `theme.dart`)

### 4.1 Spacing, Radii, Motion & Elevation
- **Spacing (`AstryxSpacing`):** `s2 = 2.dp`, `xs = 4.dp`, `s6 = 6.dp`, `sm = 8.dp`, `md = 12.dp`, `base = 16.dp`, `lg = 20.dp`, `xl = 24.dp`, `xxl = 32.dp`.
- **Radii (`AstryxRadius`):** `none = 0.dp`, `inner = 6.dp`, `element = 10.dp`, `container = 12.dp`, `sheet = 20.dp`, `page = 28.dp`, `full = 9999.dp` (pill/circle).
- **Motion (`AstryxMotion`):** `fast = 125 ms`, `medium = 300 ms`, `slow = 700 ms`; `standard = CubicBezierEasing(0.24f, 1.0f, 0.4f, 1.0f)`, `exit = CubicBezierEasing(0.3f, 0.0f, 0.6f, 0.6f)`.
- **Elevation & Figma Bezel (`bezelBorder`):**
  - Light: `low` / `med` / `high` soft black shadows; border uses `border`.
  - Dark: crisp white rim border highlight (`none` → `border`, `low` → `White @ 9%`, `med` → `White @ 12%`, `high` → `White @ 16%`) + deeper shadows.

### 4.2 Five Theme Presets (Exact Hex Values & Typography)
Stored keys (Protected): `"indigo"`, `"neutral"`, `"matcha"`, `"stone"`, `"butter"`.
*(Display name for `"indigo"` renames from `"Flowra Indigo"` → `"Flowraa Indigo"`)*

| Preset (Key) | Fonts (Body / Heading) | Light Tokens (`body`, `surface`, `card`, `popover`, `muted`, `textPrimary`, `textSecondary`, `accent`, `onAccent`, `border`, `borderEmph`, `info`) | Dark Tokens (`body`, `surface`, `card`, `popover`, `muted`, `textPrimary`, `textSecondary`, `accent`, `onAccent`, `border`, `borderEmph`, `info`) |
|---|---|---|---|
| **Flowraa Indigo** (`indigo`) | `Figtree` / `Figtree` | `#F3F4F8`, `#FFFFFF`, `#FFFFFF`, `#FFFFFF`, `#ECEDF3`, `#0F1322`, `#4B5568`, `#4F46E5`, `#FFFFFF`, `#140F1322`, `#D5D8E4`, `#0074E2` | `#111218`, `#1A1C24`, `#181A22`, `#222530`, `#20222C`, `#F3F4F8`, `#A6ACBE`, `#7B82FF`, `#0B0D18`, `#1AF3F4F8`, `#343848`, `#6D9CFE` |
| **Astryx Neutral** (`neutral`) | `Figtree` / `Figtree` | `#F1F1F1`, `#FFFFFF`, `#FFFFFF`, `#FFFFFF`, `#E7E7E7`, `#000000`, `#474747`, `#1B1B1B`, `#FFFFFF`, `#14000000`, `#D4D4D4`, `#0074E2` | `#141414`, `#222222`, `#1B1B1B`, `#262626`, `#1E1E1E`, `#FFFFFF`, `#ABABAB`, `#F1F1F1`, `#111111`, `#1AFFFFFF`, `#474747`, `#6D9CFE` |
| **Astryx Matcha** (`matcha`) | `DM Sans` / `DM Sans` | `#F0F0E0`, `#FFFFFF`, `#FFFFFF`, `#FFFFFF`, `#E7EAD4`, `#21270A`, `#5A6B2A`, `#3E481D`, `#FFFFFF`, `#DCE3CE`, `#B7C29E`, `#0074E2` | `#12140E`, `#1E2016`, `#1A1C14`, `#24281B`, `#171912`, `#C0CBA9`, `#A8BF6A`, `#C0CBA9`, `#1E2016`, `#1AC0CBA9`, `#4C552E`, `#6D9CFE` |
| **Astryx Stone** (`stone`) | `Figtree` / `Montserrat` | `#F0F0F7`, `#FFFFFF`, `#FFFFFF`, `#FFFFFF`, `#E2E2E8`, `#25252A`, `#5F5F64`, `#25252A`, `#FFFFFF`, `#1425252A`, `#C6C5D0`, `#0074E2` | `#101018`, `#1B1B21`, `#1B1B21`, `#25252A`, `#25252A`, `#F0F0F9`, `#ABABB3`, `#F0F0F9`, `#1B1B21`, `#1AF0F0F9`, `#46464E`, `#6D9CFE` |
| **Astryx Butter** (`butter`) | `Outfit` / `Outfit` | `#FDFBE4`, `#FFFFFF`, `#FFFFFF`, `#FFFFFF`, `#F3F2E2`, `#1D1C11`, `#605F52`, `#225BFF`, `#FFFFFF`, `#E5E3D4`, `#C7C4B2`, `#225BFF` | `#1A120C`, `#261A13`, `#2E2117`, `#3A2A1F`, `#2E2117`, `#F3F2E2`, `#ADAC9E`, `#F3F2E2`, `#1D1C11`, `#1AF3F2E2`, `#605F52`, `#81A9FF` |

Common shared tokens across presets:
- `lightSuccess = #198100`, `darkSuccess = #64AF4C`
- `lightWarning = #F59E0B`, `darkWarning = #FFCE2F`
- `lightError = #C9303A`, `darkError = #FF705D`
- `bgInverted`: Light `#1B1B1B`, Dark `#F1F1F1`
- `borderControl`: Light `#848489`, Dark `#6A6A70`
- `track`: Light `Black @ 12%`, Dark `White @ 16%`
- `overlayHover`: `textPrimary @ 5%`, `overlayPressed`: `textPrimary @ 10%`
- `textDisabled`: `textPrimary @ 38%`

### 4.3 15 Semantic & Categorical `AstryxTone` Pairs
`neutral`, `accent`, `info`, `success`, `warning`, `error`, `blue`, `cyan`, `green`, `orange`, `pink`, `purple`, `red`, `teal`, `yellow` — each defining `solid`, `onSolid`, `muted`, `onMuted`, `border`, `icon`, `text` for Light and Dark modes (matching `astryx_tokens.dart` lines 334–422).

### 4.4 UI Component Primitives
`AstryxCard` (`defaultCard`, `muted`, `transparent`, `tinted`), `AstryxButton` (`primary`, `secondary`, `ghost`, `destructive`; sizes `sm=34dp`, `md=42dp`, `lg=48dp`; press scale `0.975`/`0.985`), `AstryxStatusDot` (8dp pulsing), `AstryxBadge` (pill, solid/muted, optional dot/icon, compact), `AstryxBanner` (tinted header + collapsible animated body), `AstryxSegmentedControl` (sliding lens `40dp` pill), `AstryxProgressBar` (`7-8dp` track with threshold `marks`), `AstryxItem`, `AstryxDivider`, plus `TaskCard`, `ExpenseCard`, `StatCard`, `ChartCard`, `PrimaryButton`, `EmptyState`, `SectionHeader`, `PermissionBanner`, `BudgetProgressBar`, `AnimatedStatusBadge`, `ScrollingButtonLabel`, `AppFooter`, `CelebrationDialog`.

---

## 5. Complete `"flowra"` (Case-Insensitive) Occurrence Audit

Scan across `Flowraa_app/` found **335 line hits across 72 files** (plus 3 file/directory names: `flowra.iml`, `android/app/src/main/kotlin/com/flowra/`, `.../com/flowra/flowra/`).
All **178** `import 'package:flowra/...';` Dart imports and all `ios/` / `lib/` / `pubspec.*` / `test/*.dart` / `tools/release.dart` Dart code will be replaced/deleted in Step B–E. Below is every non-import occurrence grouped by category:

### 5.1 User-Visible (Rename `Flowra` → `Flowraa`)
- `android/app/src/main/AndroidManifest.xml:33` — `android:label="Flowra"` → `"Flowraa"`
- `android/app/src/main/res/values/strings.xml:3` — `<string name="app_name">Flowra</string>` → `Flowraa`
- `android/app/src/main/res/values/strings.xml:4` — `accessibility_service_description` (`Used by Flowra Study Lock... Flowra operates 100% offline...`) → `Flowraa`
- `android/app/src/main/kotlin/com/flowra/flowra/StudyLockOverlayActivity.kt:208` — `text = "Return to Flowra"` → `"Return to Flowraa"`
- `lib/main.dart:190` — `title: 'Flowra'` → `'Flowraa'`
- `lib/design_system/astryx_tokens.dart:12` — `'Flowra Indigo'` → `'Flowraa Indigo'` (keep key `'indigo'`)
- `lib/screens/donation_screen.dart:83` — `"Flowra Donation"` → `"Flowraa Donation"`
- `lib/screens/donation_screen.dart:250` — `'Support Flowra'` → `'Support Flowraa'`
- `lib/screens/donation_screen.dart:261` — `'Flowra is free and 100% offline...'` → `'Flowraa is free...'`
- `lib/screens/donation_screen.dart:361` — `'...Flowra does not store card or bank details.'` → `'Flowraa does not store...'`
- `lib/screens/donation_screen.dart:380` — `'Your donation helps keep Flowra free and ad-free.'` → `'...Flowraa free...'`
- `lib/screens/donation_screen.dart:478` — `'Flowra • $ver'` → `'Flowraa • $ver'`
- `lib/screens/donation_screen.dart:506` — `'If Flowra helps you...'` → `'If Flowraa helps you...'`
- `lib/screens/settings_screen.dart:148` — `'...allow Flowra under Do Not Disturb exceptions... → Apps → Flowra → Notifications.'` → `Flowraa`
- `lib/screens/settings_screen.dart:298` — `.replaceFirst('Flowra ', '')` → `.replaceFirst('Flowraa ', '')`
- `lib/screens/settings_screen.dart:403` — `title: 'About Flowra'` → `'About Flowraa'`
- `lib/screens/settings_screen.dart:679` — `'Flowra'` (About dialog header) → `'Flowraa'`
- `lib/screens/study_lock_screen.dart:225` — `'Tap the "Open Flowra App Info" button below.'` → `Flowraa`
- `lib/screens/study_lock_screen.dart:253` — `'...trust Flowra... using Flowra in Self-Discipline Mode...'` → `Flowraa`
- `lib/screens/study_lock_screen.dart:266` — `label: 'Open Flowra App Info'` → `'Open Flowraa App Info'`
- `lib/utils/constants.dart:9,23,25,32` — `appName = 'Flowra'`, `aboutFlowraDescription`, `companyMission`, `donationUpiName = 'Flowra Developer'` → `Flowraa` / `Flowraa Developer`
- `lib/services/app_version_service.dart:22` — `appName: 'Flowra'` (replaced by `R.string.app_name` / `BuildConfig`)
- `ios/Runner/Info.plist:10` — `<string>Flowra</string>` (deleted in Step B with `ios/`)

### 5.2 Code Names, Comments, CSV Names & Tests (Rename `Flowra` → `Flowraa` / `flowra` → `flowraa`)
- **Dart identifiers & comments (ported to Kotlin equivalents):**
  - `lib/main.dart:1,54,59,60,63,66` — `FlowraApp` → `FlowraaApp` (and `FlowraaApplication` for Hilt `@HiltAndroidApp`)
  - `lib/utils/constants.dart:1,22` — `aboutFlowraDescription` → `aboutFlowraaDescription` + file doc comment
  - `lib/design_system/astryx.dart:1`, `astryx_tokens.dart:1,549`, `utils/theme.dart:1,3`, `widgets/common_widgets.dart:1` — comments
  - `lib/services/study_lock_native_service.dart:14` — `MethodChannel` deleted in native rewrite
- **Kotlin comments:**
  - `StudyLockOverlayActivity.kt:24,206` — comments mentioning `Flowra` → `Flowraa`
- **CSV Export Filenames:**
  - `lib/services/export_service.dart:29` — `flowra_expenses_$safeName.csv` → `flowraa_expenses_$safeName.csv`
  - `lib/services/export_service.dart:64` — `flowra_tasks_$safeName.csv` → `flowraa_tasks_$safeName.csv`
- **Tests (ported to JUnit & Compose UI tests):**
  - `test/standalone_verification_test.dart:134`
  - `test/screens/donation_screen_test.dart:16,18,80`
  - `test/screens/settings_screen_test.dart:60,63,81,82,86`
  - `test/screens/*` & `lib/*` 178 `import 'package:flowra/...'` lines (removed with Dart files)
- **Misc:** `assets/.gitkeep:1` (`# Flowra assets directory`), `flowra.iml` (IDE Flutter file deleted in Step B)

### 5.3 Build, CI, Release & Documentation
- `.github/workflows/ci.yml` (L1, L91, L98, L105, L106, L112, L114, L115) — rename `Flowra CI/CD Pipeline` → `Flowraa CI/CD Pipeline`, `flowra-release-apk`/`aab` → `flowraa-release-apk`/`aab`, `Flowra-${{ github.ref_name }}.apk`/`.aab` → `Flowraa-${{ github.ref_name }}.apk`/`.aab`, `Flowra ${{ github.ref_name }}` → `Flowraa ${{ github.ref_name }}`.
- `.env.example:1` — `# Flowra App — ...` → `# Flowraa App — ...`.
- `tools/release.dart` (replaced by Gradle release script), `tools/release.ps1:1`, `tools/release.sh:2` — rename `Flowra` → `Flowraa`, output `Flowraa-v<version>.apk`.
- `README.md` (all 24 hits) — rewrite completely for native Kotlin/Gradle stack as `Flowraa`, resetting version section to `1.0.0 — Flowraa (native Kotlin rewrite)` and moving Flutter `v1.0.0`/`v1.1.0`/`v1.2.0` under `Legacy Flowra (Flutter) releases` with original links intact.
- `CHANGELOG.md` (7 hits) — add `1.0.0 — Flowraa (native Kotlin rewrite)` at top and move old Flutter entries under `Legacy Flowra (Flutter) releases`.
- `releases/releases.json` (17 hits) — add new `1.0.0` entry (`"line": "native"`, `Flowraa-v1.0.0.apk`), keep legacy `1.2.0`, `1.1.0`, `1.0.0` entries untouched with `"line": "legacy"`.
- `pubspec.yaml:1,2` & `ios/Flutter/*` — deleted in Step B.

### 5.4 Protected (Do NOT Rename under `OPTION = A`)
- **Android Package / Application ID / Namespace & Folder Structure:**
  - `android/app/build.gradle:14,30` — `namespace = "com.flowra.flowra"`, `applicationId = "com.flowra.flowra"`
  - `AndroidManifest.xml:3` — `package="com.flowra.flowra"` (and Kotlin package `package com.flowra.flowra` + `kotlin/com/flowra/flowra/` directory)
  - `lib/services/app_version_service.dart:23` — `'com.flowra.flowra'`
- **Intent Actions:**
  - `AndroidManifest.xml:123–125` & `StudyLockActionReceiver.kt:19–21` — `com.flowra.flowra.ACTION_ACCEPT_STUDY_LOCK`, `ACTION_REJECT_STUDY_LOCK`, `ACTION_END_STUDY_LOCK`
  - `StudyLockService.kt:31–32` — `com.flowra.flowra.START_LOCK`, `com.flowra.flowra.STOP_LOCK`
- **Database & Preferences Files + Keys:**
  - `lib/services/database_service.dart:27` — `'flowra.db'`
  - `StudyLockManager.kt:17` — `PREFS_NAME = "flowra_study_lock_prefs"`
  - All `SharedPreferences` keys (`onboarding_complete`, `currency_symbol`, `currency_code`, `monthly_budget`, `theme_mode`, `astryx_theme_preset`, `pre_alert_enabled`, `pre_alert_minutes`, `show_next_task_notif`, `user_name`, `user_role`, `study_lock_master_enabled`, `key_*`) and stored preset key `'indigo'`.
- **GitHub URLs, Legacy Release URLs & Signing Assets:**
  - `lib/utils/constants.dart:12`, `pubspec.yaml:5–7`, `README.md`, `CHANGELOG.md` — `https://github.com/Itzjay169/Flowra`, `https://itzjay169.github.io/Flowra/` *(see Note 3 below)*
  - `releases/releases.json` legacy `v1.0.0`, `v1.1.0`, `v1.2.0` `apkFileName` & `downloadUrl` / `githubReleaseUrl`
  - Signing files (`key.properties`, `upload-keystore.jks`)

---

## 6. Technical Proposals & Confirmations Before Step B

1. **Charts (`Vico` vs `MPAndroidChart` + Compose `Canvas`):**
   - `ReportsScreen` (`This Week` bar chart, `Category Breakdown` bar chart) and `ExpensesScreen` (`Last 30 Days Trend` curved area line chart) map cleanly to **Vico** (`vico-compose-m3`), or **MPAndroidChart**.
   - However, `ExpensesScreen` also has a **`By Category` Donut PieChart** with percentage labels, which Vico does not provide natively.
   - **Proposal:** Use **Vico (`compose-m3`)** for the Line and Bar charts and a crisp **Jetpack Compose `Canvas` Donut PieChart** (matching `fl_chart`'s center hole, `2dp` section gaps, percentage labels, and legend) — *or* use **MPAndroidChart** for all 3 chart types if you prefer a single chart dependency. Let me know which you prefer (defaulting to Vico + Compose Canvas Donut unless you choose MPAndroidChart).
2. **Bundled Offline Fonts (`res/font/`):**
   - `AstryxThemePreset` specifies `Figtree`, `DM Sans`, `Montserrat`, and `Outfit`. We will check/fetch the official static `.ttf` weights into `res/font/` so typography works 100% offline.
3. **GitHub Repo URL (`Itzjay169/Flowra` vs `Itzjay169/Flowraa`):**
   - Under `Protected`, the prompt specifies leaving the GitHub repo URL untouched (`https://github.com/Itzjay169/Flowra`), while the earlier split step set this repo's remote to `https://github.com/Itzjay169/Flowraa.git`. Please confirm whether `AppConstants.githubRepoUrl`, `README.md`, and the new `1.0.0` entry in `releases/releases.json` should keep `https://github.com/Itzjay169/Flowra` (Protected) or point to `https://github.com/Itzjay169/Flowraa`.
4. **Signing Note:**
   - Earlier `assembleRelease` check failed against `android/app/upload-keystore.jks` with `keystore password was incorrect` (no secrets were printed or modified). Debug builds will work via debug signing; release signing will fall back if `key.properties` is absent or needs matching credentials/secrets before pushing a release build.
5. **Existing Git Tag `v1.0.0`:**
   - `v1.0.0` currently exists in the parent repo history; per your instruction, we will **not** run `git tag` automatically and will ask you at Step E whether to delete/retag or use another tag name.
