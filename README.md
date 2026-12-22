# Flowraa ⏳💰

[![CI/CD Pipeline](https://github.com/Itzjay169/Flowraa_App/actions/workflows/ci.yml/badge.svg)](https://github.com/Itzjay169/Flowraa_App/actions/workflows/ci.yml)
![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin-2.3-7F52FF?logo=kotlin&logoColor=white)
![UI](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)

**Flowraa** is a fast, 100% offline-first native Android application crafted by **Vexora Technology** (Lead Developer: **Jay**). It combines a role-adaptive routine and timetable planner with exact alarm reminders, Study Lock distraction blocking, a Pomodoro focus timer, daily expense and monthly budget tracking, and visual reports.

> **Zero Cloud. Zero Ads. Complete Privacy.**  
> All tasks, routines, Study Lock sessions, expenses, and budgets stay 100% on your device in a local Room SQLite database. The app works completely offline across airplane mode, battery saver, app restarts, and device reboots.

---

## 📦 Version

> **Current Release**: `1.0.1 — Study Lock custom timing, buttonless overlay & in-app updater` (`versionCode = 5`, package `com.flowra.flowra`)  
> Release metadata is tracked in [CHANGELOG.md](CHANGELOG.md) and [releases/releases.json](releases/releases.json).

---

## ✨ Features

- **Onboarding & Role Selection**: 3-page setup flow with role-adaptive task categories (`Student`, `Working Professional`, `Other`), currency, optional monthly budget, and notification/exact alarm permission requests.
- **Home Dashboard**: Live greeting, streak banner, Study Lock shield status card, next-up task card with live countdown, quick actions (`Add Task`, `Add Expense`, `Focus Timer`, `Study Lock`), today stats, and today's schedule.
- **Timetable & Add/Edit Task**: Horizontal week selector, date picker, subject filter chips, swipe actions, repeat rules (`Once`, `Daily`, `Weekdays`, `Weekly`, `Custom` with 30-day recurring instance generation), priority levels, notification style selection, Study Lock toggle for study-type subjects, and time-collision detection.
- **Exact Reminders (Offline)**:
  - Four notification channels (`study_alerts_v2`, `task_alarm_alerts_v2`, `study_lock_prompt_v1`, `study_lock_active_v1`).
  - `AlarmManager.setExactAndAllowWhileIdle` (with safe inexact fallback) and `fullScreenIntent` for alarm-style / critical reminders and Study Lock prompts.
  - Optional 5, 10, or 15 minute pre-alerts.
  - Inline background notification actions (`▶ Start Now`, `⏰ Snooze 10m`, `✓ Done`) powered by `BroadcastReceiver` + `goAsync()` without opening the app.
  - Automatic rescheduling after reboot, package update, time change, timezone change, and locale change.
- **Focus / Pomodoro Mode**: Presets (`25m`, `45m`, `60m` study; `5m`, `15m` break) plus custom dialog (`1–720m`), circular progress dial, task linking with auto-completion, early completion with haptics, rotating quotes, and confetti celebration dialog.
- **Expenses & Budgets**: Today/This Month stat cards, monthly budget progress bar with 80% marker, Compose `Canvas` donut category chart, Vico 30-day curved spending trend line chart, top category & most expensive day tiles, Day/Week/Month grouping, search, category chips, add/edit/delete, and automatic 80% / 100% budget warning notifications.
- **Reports & Analytics**: `Schedule` and `Money` tabs with stat grids, Vico weekly completed tasks bar chart (highlighting today), today's summary card, category breakdown bar chart, month-over-month comparison banner, and spending insight banner.
- **Study Lock — Distraction Blocker**:
  - `Status`, `Blocked`, and `History` tabs backed directly by Kotlin `StudyLockManager`, `StudyLockService` (500ms `UsageStatsManager` loop), `StudyLockAccessibilityService` (instant window state interceptor), and `StudyLockOverlayActivity`.
  - Master shield toggle, enforcement mode banner (`Full Distraction Blocker` vs `Self-Discipline`), Android 13+ restricted-settings setup guide (`Open Flowraa App Info`), 6 permission health checks with deep links, searchable blocked-apps manager with installed-app picker & reset defaults, session history with expandable attempt logs, and confetti celebration on completion.
- **Settings & CSV Export**: Notification & exact alarm permission tiles, DND tip, pre-alert toggle/time, profile name & role, Light/Dark/System theme mode, 5 switchable Astryx palettes (`Flowraa Indigo`, `Astryx Neutral`, `Astryx Matcha`, `Astryx Stone`, `Astryx Butter`), currency & monthly budget dialogs, CSV export (`flowraa_expenses_*.csv`, `flowraa_tasks_*.csv`) via Android Storage Access Framework / `MediaStore.Downloads`, Clear All Data wipe (re-seeding defaults), and `About Flowraa` displaying `BuildConfig.VERSION_NAME`.
- **About the Developer & Support**: Vexora Technology intro card with GitHub & Instagram links, preset (`₹10`, `₹20`, `₹50`, `₹100`) and custom donation amounts, UPI chooser intent (`upi://pay`), copy UPI ID button & long-press, Vexora overview card, and version footer.

---

## 🛠 Tech Stack

| Layer | Technology |
|---|---|
| Language | 100% Kotlin (`2.3.21`), JDK 17 bytecode |
| UI | Jetpack Compose, Material 3, Navigation Compose |
| Architecture | MVVM (`ViewModel` + `StateFlow`), Repositories |
| Dependency Injection | Hilt (`2.58`) |
| Database | Room (`2.8.5`, `flowra.db` v4 with v1–v3 & `timecash.db` migration) |
| Preferences | `SharedPreferences` (`flowra_settings_prefs` + `flowra_study_lock_prefs`) |
| Scheduling & Alerts | `AlarmManager`, `NotificationCompat`, `BroadcastReceiver` |
| Charts | Vico `2.5.1` (`compose-m3`) + Compose `Canvas` donut chart |
| Date / Time | `java.time` (offline) |
| Typography | Bundled static `.ttf` fonts in `res/font/` (`Figtree`, `DM Sans`, `Montserrat`, `Outfit`) |
| Build System | Gradle Kotlin DSL (`9.3.0`) + Version Catalog (`gradle/libs.versions.toml`), `minSdk 26`, `compileSdk 36`, `targetSdk 36` |
| Testing | JUnit 4, Robolectric `4.18.1`, Compose UI Test (`ui-test-junit4`) |

---

## 🏗 Architecture Tree

```text
Flowraa_app/
├── .github/workflows/
│   └── ci.yml                             # Lint, unit tests, APK/AAB build & tag release
├── app/
│   ├── build.gradle.kts                   # App config (versionName 1.0.1, versionCode 5)
│   ├── schemas/                           # Exported Room JSON schema (v4)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml        # Permissions, services, activities, receivers
│       │   ├── kotlin/com/flowra/flowra/
│       │   │   ├── FlowraaApplication.kt  # Hilt root, Study Lock init & startup reschedule
│       │   │   ├── MainActivity.kt        # Edge-to-edge host & notification deep links
│       │   │   ├── StudyLock*.kt          # Manager, Service, Accessibility, Overlay, Receivers
│       │   │   ├── core/                  # Constants, java.time/currency/recurrence helpers, BuildConfig version
│       │   │   ├── data/                  # Room entities/DAOs/migrations, SharedPreferences, repositories
│       │   │   ├── di/                    # Hilt modules & FlowraaEntryPoint
│       │   │   ├── domain/                # Models & TaskNotificationScheduler interface
│       │   │   ├── platform/              # AlarmManager scheduler, receivers, CSV ExportService
│       │   │   └── ui/
│       │   │       ├── theme/             # Astryx tokens (5 presets, 15 tones), FlowraaTheme
│       │   │       ├── components/        # Astryx primitives, CommonWidgets, CelebrationDialog, AppFooter
│       │   │       ├── navigation/        # FlowraaNavGraph & 5-tab MainShellScreen
│       │   │       └── screens/           # onboarding, home, timetable, task, focus, expenses, reports, studylock, settings, donation
│       │   └── res/                       # Bundled fonts, launcher icons, vexora_logo, strings, themes, accessibility XML
│       └── test/kotlin/com/flowra/flowra/ # JUnit + Robolectric + Compose UI tests
├── gradle/
│   ├── libs.versions.toml                 # Centralized dependency versions
│   └── wrapper/
├── releases/
│   └── releases.json                      # Native + legacy release metadata
├── tools/
│   ├── release.ps1                        # Gradle release helper (Windows PowerShell)
│   └── release.sh                         # Gradle release helper (Linux/macOS/Git Bash)
├── .env.example                           # CI signing secret template
├── CHANGELOG.md                           # Version history
├── DEVIATIONS.md                          # Documented native platform differences
├── FEATURE_PARITY.md                      # Completed feature parity checklist
└── README.md
```

> The companion website lives in a separate repository: [VexoraTechnology/Flowraa_Web](https://github.com/VexoraTechnology/Flowraa_Web).

---

## 🔒 Android Permissions

| Permission | Purpose |
|---|---|
| `POST_NOTIFICATIONS` | Task reminders, pre-alerts, budget warnings, and Study Lock notifications (Android 13+). |
| `SCHEDULE_EXACT_ALARM` | Trigger task reminders at the exact scheduled minute. |
| `USE_EXACT_ALARM` | Exact alarms on Android 14+ for alarm/reminder apps. |
| `RECEIVE_BOOT_COMPLETED` | Reschedule pending alarms and restore active Study Lock sessions after reboot. |
| `USE_FULL_SCREEN_INTENT` | Show full-screen heads-up reminders for alarm-style/critical tasks and Study Lock prompts. |
| `PACKAGE_USAGE_STATS` | Detect foreground apps during active Study Lock sessions (`UsageStatsManager`). |
| `SYSTEM_ALERT_WINDOW` | Show the distraction barrier overlay over blocked apps. |
| `FOREGROUND_SERVICE` | Keep the Study Lock monitor and timer notification running reliably. |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Android 14+ foreground service subtype declaration for distraction blocking. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Prevent OS power savers from stopping active Study Lock sessions. |
| `BIND_ACCESSIBILITY_SERVICE` | Optional event-driven window interceptor for fast redirection away from blocked apps. |
| `VIBRATE` & `WAKE_LOCK` | Alarm vibration patterns and screen wake at reminder time. |
| `WRITE_EXTERNAL_STORAGE` (`maxSdk 28`) | Legacy CSV export support on Android 9 and below. |
| `READ_EXTERNAL_STORAGE` (`maxSdk 32`) | Legacy storage compatibility on Android 12 and below. |
| `INTERNET` | External UPI intents and optional developer profile links (core app is 100% offline). |

---

## 🚀 Building & Testing

### Prerequisites
- Android SDK (`minSdk 26`, `compileSdk 36`, `targetSdk 36`)
- JDK 17+

### Common Gradle Commands

```bash
# Build debug APK
./gradlew assembleDebug

# Run all unit & Compose UI tests (Robolectric)
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug

# Build release APK & AAB (uses key.properties if valid, otherwise debug signing)
./gradlew assembleRelease bundleRelease
```

On Windows PowerShell, use `.\gradlew.bat` instead of `./gradlew`.

Outputs:
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
- Release APK: `app/build/outputs/apk/release/app-release.apk`
- Release AAB: `app/build/outputs/bundle/release/app-release.aab`

### Signing Configuration
CI reads `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`, and `KEY_ALIAS` secrets (see `.env.example`) to materialize `app/upload-keystore.jks` and `key.properties`. Never commit keystores or `key.properties`.

---

## 📦 Release Automation

```powershell
# Windows PowerShell
.\tools\release.ps1 -bump patch -notes "Updated feature; Fixed bug"
```

```bash
# Linux / macOS / Git Bash
./tools/release.sh --bump patch --notes "Updated feature; Fixed bug"
```

Scripts bump `app/build.gradle.kts`, run `assembleRelease`, copy `releases/Flowraa-v<version>.apk`, and compute its SHA-256 checksum without creating git tags automatically.

---

## 👨‍💻 Developer & Company

Crafted by **Vexora Technology** — *Innovating Today. Building Tomorrow.*  
Lead Developer: **Jay** ([@Itzjay169](https://github.com/Itzjay169))

- **GitHub**: [github.com/Itzjay169](https://github.com/Itzjay169)
- **Instagram**: [@jay_dev._._](https://www.instagram.com/jay_dev._._)
- **Repository**: [github.com/Itzjay169/Flowraa_App](https://github.com/Itzjay169/Flowraa_App)
- **Website Repo**: [github.com/VexoraTechnology/Flowraa_Web](https://github.com/VexoraTechnology/Flowraa_Web)

---

© 2026 Vexora Technology. All rights reserved.
