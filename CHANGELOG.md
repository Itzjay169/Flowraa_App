# Changelog

All notable changes to the **Flowraa** project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [1.0.3] - 2026-12-28 — Complete React 19 + 3D Glass UI Redesign & Study Lock Reliability

### Added
- **Offline Hybrid WebView UI (`web-ui/` + `ui/webview/`)**: Redesigned every screen, sheet, and dialog with React 19, TypeScript, Vite, Astryx (`@astryxdesign/core@0.7.36`), GSAP (`useGSAP`), and Three.js / React Three Fiber, bundled offline inside `app/src/main/assets/web/` and served via `WebViewAssetLoader`.
- **Origin-Locked Typed Bridge (`FlowraaWebBridge`)**: Uses `WebViewCompat.addWebMessageListener` locked strictly to `https://appassets.androidplatform.net` with schema validation, native haptics, Compose `WindowInsets` forwarding (status bar, 3-button/gesture navigation bar, cutouts, IME), back-button handling (modals first), and full state restoration.
- **3D & Motion System**: First-launch 3D logo intro (<1.5s, Skip), single WebGL sculpture per screen (paused on hide, disposed on unmount, gyroscope-reactive on Home), layered glass cards with unified top-left studio lighting, tactile press + light sweep + ripple buttons, 3D spring switches, shimmer loading, and low-end / battery-saver / reduced-motion fallbacks.
- **Real App Icons in Study Lock**: Displays native launcher app icons (cached PNG data URIs) in Blocked Apps and the Add App picker.
- **Landscape Support**: Unlocked orientation in `MainActivity` and added responsive multi-column grids.

### Changed
- **Study Lock Overlay (`StudyLockOverlayActivity`)**: Replaced the legacy emoji/solid-color layout with a layered obsidian-glass surface, custom vector shield emblem, progress ring bar, and inset-safe padding.
- **First-Time Setup Placeholder**: Changed the onboarding name input placeholder from `"e.g. Alex"` to `"e.g. Jay"` (in both the new Web UI and fallback Compose screen/test).
- **Empty States & Bottom Navigation**: Added floating glass bottom nav with sliding pill indicator, top/bottom scroll scrims, inline empty-state CTAs (removing FAB overlap on empty lists), and currency-neutral receipt icons.
- **Version Bump**: Updated `versionName = "1.0.3"` (`versionCode = 7`).

### Fixed
- **Study Lock Reliability**: Synchronized `neverBlocked` and `blockedPackages` for thread safety, added a BAL-proof `WindowManager` `TYPE_APPLICATION_OVERLAY` glass shield inside `StudyLockService` (alongside `StudyLockOverlayActivity`), added `ServiceCompat.startForeground` special-use typing, fixed same-millisecond `UsageEvents` deduplication and stats fallback, ignored transient System UI overlays, guarded boot/overlay launches with `runCatching`, restricted legacy `MOVE_TO_FOREGROUND` checks to pre-Q, and prevented misleading `"Blocker ready"` status or silent timer-only starts when `Usage Access` / `Display Over Other Apps` are missing.
- **Authentic Brand Logos & Cleaner Home Header**: Replaced generic icon placeholders across `Study Lock`, `Settings`, `Donation`, `Onboarding`, startup intro, and the lock overlay with real bundled `Flowraa` and `Vexora Technology` logos, `GitHub`/`Instagram`/`UPI` marks, native launcher icons (96×96 PNGs) for installed apps + History attempts, and official brand SVG icons for uninstalled default blocked apps (Discord, Netflix, Reddit, Snapchat, X/Twitter, etc.). Removed the 3D orbital element from the Home greeting header.
- **WebView Insets & Performance**: Removed conflicting `WebView` `OnApplyWindowInsetsListener` in favor of Compose `WindowInsets`, lazily serialized installed app icons, eliminated duplicate `"Allowed"` subtitles in Settings, and tightened wrapping on the Study Lock Shield card.

---

## [1.0.2] - 2026-12-28 — Usage Access-Only Study Lock, Motion Polish & Safety Allowlist

### Added
- **Motion System (`ui/motion`)**: Added animated `FocusRing`, card entrance choreography, live active-lock border, flame streak pulse, animated bottom navigation indicator, and smooth tab transitions respecting reduced-motion settings.
- **Safety Allowlist (`neverBlocked`)**: System settings, System UI, package installer, permission controller, default dialer, and major UPI payment apps (Google Pay, PhonePe, Paytm, BHIM) can never be blocked during Study Lock.
- **Privacy Policy Link & Alarm Permission Reschedule**: Added a Privacy Policy row in Settings and registered `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` to reschedule task alarms automatically.
- **Emulator Test Workflow**: Added `.github/workflows/emulator-test.yml` and `tools/emulator_test.sh` for pre-release Android 14 verification.

### Changed
- **Removed Accessibility Service**: Study Lock now uses `UsageStatsManager` + `SYSTEM_ALERT_WINDOW` exclusively (`StudyLockAccessibilityService` and its XML config removed) for broader UPI/banking app compatibility and cleaner APK installs. Retained `INTERNET` and `REQUEST_INSTALL_PACKAGES` for the in-app GitHub Release updater.
- **Minimal Permissions**: Removed unused `USE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, and legacy storage permissions.
- **CI Release Guard**: Fails tag builds if the release APK is debug-signed.
- **Version Bump**: Updated `versionName = "1.0.2"` (`versionCode = 6`).

### Fixed
- **Startup Crash After Onboarding**: Fixed a `NullPointerException` in `StudyLockRepository` where `_permissions = MutableStateFlow(checkPermissions())` wrote to `_permissions.value` before initialization completed; added null-safe system service lookups and a regression test (`StudyLockRepositoryTest`).
- **Study Lock Edge Cases**: Preserved an explicitly empty blocked-apps list instead of refilling defaults, and capped elapsed session duration at the planned end time if found expired later.

---

## [1.0.1] - 2026-12-22 — Custom Study Lock Duration, Buttonless Overlay & In-App Updater

### Added
- **In-App GitHub Release Updater**: Automatically checks public GitHub Releases on launch, compares semantic versions against `BuildConfig.VERSION_NAME`, displays a download progress dialog with SHA-256 integrity verification, handles Android unknown-sources permission, and launches the in-place APK installer via `FileProvider`. Also adds a persistent update banner on Home and a **Check for Updates** row in Settings.
- **Custom Study Lock Timing**: Added a `Custom` duration option in Study Lock with Hours and Minutes inputs (`1 min` to `12 hours / 720 min`) and `HH:MM:SS` countdown formatting.

### Changed
- **Study Lock Overlay**: Removed `Return to Flowraa`, `Go to Home Screen`, and `End Study Session Early` buttons from the blocking overlay and updated the layout with Astryx dark elevation styling and tabular numerals (`tnum`).
- **UI Polish**: Applied tabular numerals to timers and stat counters across Home and Study Lock.
- **Version Bump**: Updated `versionName = "1.0.1"` (`versionCode = 5`).

---

## [1.0.0] - 2026-12-22 — Flowraa (native Kotlin rewrite)

### Added
- **100% Native Android (Kotlin)**: Rewritten with Jetpack Compose, Material 3, Navigation Compose, MVVM (`ViewModel` + `StateFlow`), Hilt DI, Room (`flowra.db` v4), `AlarmManager` + `NotificationCompat`, `java.time`, Vico charts (`compose-m3`) + Compose `Canvas` donut chart, and bundled offline static fonts (`Figtree`, `DM Sans`, `Montserrat`, `Outfit`).
- **Seamless Upgrade Path (`OPTION A`)**: Preserves package ID `com.flowra.flowra` with `versionCode = 4`, migrates legacy `flowra.db` (v1–v3) and `timecash.db`, and imports `FlutterSharedPreferences` (`flutter.*` keys) once on first launch.
- **Background Notification Actions**: `Start Now`, `Snooze 10m`, and `Done` execute via `BroadcastReceiver` + `goAsync()` without opening the app UI. Alarms reschedule on boot, app update, time, timezone, and locale changes.
- **Study Lock Attempt Logs & Reset Defaults**: Direct Kotlin state integration with `StudyLockManager` (replacing `MethodChannel`), expandable session attempt logs from `study_lock_attempts`, and default blocked-app reset control.
- **Gradle Release & CI Pipeline**: Automated GitHub Actions workflow (`lintDebug`, `testDebugUnitTest`, `assembleRelease`, `bundleRelease`) and Gradle-based `tools/release.ps1` / `tools/release.sh` scripts producing `Flowraa-v<version>.apk`.
- **Unit & Compose UI Test Suite**: Ported JUnit and Robolectric Compose UI tests across models, helpers, Room migrations, preferences migration, notifications, Astryx design system, CSV export, and all screens.

### Changed
- **App Rebrand**: Renamed user-visible branding, strings, theme display name (`Flowraa Indigo`), CSV filenames (`flowraa_expenses_*.csv`, `flowraa_tasks_*.csv`), and release artifacts (`Flowraa-v<version>.apk`) from `Flowra` to `Flowraa`.
- **Version Reset**: Set `versionName = "1.0.0"` (`versionCode = 4`), sourced exclusively from `BuildConfig` everywhere displayed.
- **Release Metadata**: Added `"line": "native"` / `"line": "legacy"` discriminator in `releases/releases.json`.

---

## Legacy Flowra (Flutter) releases

### [1.2.0] - 2026-11-02

#### Added
- **Study Lock Self-Discipline Fallback Mode**: When Android 13+ restricted settings prevent Usage Access or Accessibility permissions on sideloaded installs, Flowra now offers a Self-Discipline / Focus Timer mode instead of being non-functional.
- **Restricted Settings Guidance**: Step-by-step instructions for users to enable restricted permissions via App Info → Allow Restricted Settings, with an "Open Flowra App Info" button.
- **Auto-Recheck Permissions on Resume**: Study Lock screen now uses `WidgetsBindingObserver` to automatically recheck permissions when users return from system settings.
- **Enforcement Mode Banner**: Clear visual indicator showing whether the app is in "Full Distraction Blocker" or "Self-Discipline" mode.
- **Website Mobile Responsive Design**: Full responsive support for 320px, 375px, 768px, 1024px, and 1440px breakpoints with no horizontal overflow.
- **Reduced Motion Support**: `prefers-reduced-motion` CSS media query for accessibility.
- **Website `.env.example`**: Template for contact form configuration.

#### Changed
- **Branding**: All references updated to "Vexora Technology" with "Lead Developer: Jay" preserved only in About Flowra descriptions. Copyright standardized to "© 2026 Vexora Technology. All rights reserved."
- **Version Display**: Clean version name only (e.g., "Version 1.2.0") — build numbers no longer shown to users.
- **Contact Form Email**: Suggestion submissions now routed to `magicianbusiness30@gmail.com`.
- **Folder Structure**: Flutter app moved to `app/` subdirectory; website remains in `website/`. CI/CD workflows updated accordingly.
- **CI/CD**: Updated `actions/setup-java` to v5, added `working-directory: app` to CI jobs, removed failing `java-kotlin` and `swift` CodeQL matrix entries, deploy-pages uses `peaceiris/actions-gh-pages@v4`.
- **Onboarding**: Changed placeholder name from "Jay" to "Alex" in onboarding hint text.
- Bottom navigation menu streamlined to 5 core items (Home, Timetable, Expenses, Reports, Settings), removing Study Lock from menu per user request.
- GitHub repository remotes, badges, and documentation updated to `https://github.com/Itzjay169/Flowra`.
- Live website published at `https://itzjay169.github.io/Flowra/`.

#### Fixed
- **Study Lock Permission Cards**: All permission descriptions now explain Android 13+ restricted settings behavior honestly.
- **Website Horizontal Overflow**: Fixed CSS grid `minmax` causing overflow on small screens (320px).
- **Website Mobile Menu**: Hamburger menu now works correctly at all breakpoints.
- **CI Pipeline**: Fixed `flutter analyze` failure caused by unrecognized `unnecessary_import` lint rule.
- **CodeQL Workflow**: Removed `java-kotlin` and `swift` autobuild entries that cannot build Flutter projects.

---

### [1.1.0] - 2026-10-14

#### Added
- **Study Lock — Distraction Blocker**:
  - Optional "Enable Study Lock when task starts" toggle on study/focus tasks.
  - High-priority full-screen start notification with "Accept & Start Study Lock" and "Reject / Skip Lock" actions.
  - Real-time foreground app blocker utilizing `UsageStatsManager` and `AccessibilityService` fallback.
  - Immersive full-screen "Study Mode Active" overlay displaying live remaining countdown, motivational quotes, blocked attempts counter, and quick exit options.
  - Customizable blocked apps list with search and installed apps picker.
  - Dedicated "Study Lock" navigation section with master toggle, permission status check cards, and detailed session history.
- **Modernized UI & Animations**:
  - `AnimatedStatusBadge` with fluid color and icon transitions.
  - Particle confetti celebration dialog on focus session completion.
  - Dynamic Material 3 dark/light elevation and styling.

#### Changed
- SQLite database upgraded to version 3 with schema migration adding `enable_study_lock` to tasks and creating `blocked_apps`, `study_lock_sessions`, and `study_lock_attempts` tables.
- Bottom navigation footer (`AppFooter`) expanded to 6 fixed navigation items.
- Upgraded project release version to `1.1.0+2`.

#### Fixed
- Exact alarm permission handling across Android 12–16 with graceful inexact fallback.
- Session timer resilience across device reboot, app backgrounding, and timezone updates.

---

### [1.0.0] - 2026-09-28

#### Added
- **Study Timetable & Routine Planner**: Daily and weekly interactive timeline, subject filter chips, date navigation, and time collision detection.
- **Strong & Exact Reminders**: High-priority offline notifications with Android exact alarm scheduling (`SCHEDULE_EXACT_ALARM`, `USE_EXACT_ALARM`) and reboot recovery via `RECEIVE_BOOT_COMPLETED`.
- **Study Focus & Pomodoro Mode**: Distraction-free countdown timer with preset study durations (25m, 45m, 60m) and optional break intervals.
- **Daily Expense & Monthly Budget Tracker**: Quick expense logging with categories, payment method tagging, and automatic 80% / 100% budget threshold alerts.
- **Reports & Analytics**: Study completion rate analytics, 30-day spending trends, and category breakdown charts.
- **Data Privacy & Export**: 100% offline SQLite storage with CSV export for expenses and safe data wipe controls.
- **Developer Support**: Optional donation screen with preset amounts and direct UPI deep-linking (`upi://pay`).
- **Automated CI/CD**: GitHub Actions pipeline for lint validation, test suite execution, and automated release artifact generation.
- **Comprehensive Test Suite**: Unit and widget tests covering data models, provider logic, services, and core UI screens.

#### Changed
- Complete deep rebrand to **Flowra** (package `com.flowra.flowra`, custom branding, logos, app icons, and links).
- Modularized bottom navigation app footer and updated copyright notices.
- Release signing configuration via `key.properties`.

#### Fixed
- Notification alarm triggers for Android 13/14+ exact alarm policies.
- Viewport overflow in `StudyFocusScreen` using responsive scroll view and adaptive spacing.
- AndroidX and Jetifier build properties in `gradle.properties`.
- Lint cleanups across all providers and screens.
