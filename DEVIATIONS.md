# Deviations & Native Implementation Notes

This file documents every unavoidable difference between the legacy Flutter implementation and the 100% native Android Kotlin rewrite of **Flowraa**. No user-facing feature, setting, data field, or behaviour was removed.

1. **Charts (`Vico 2.5.1` + Compose `Canvas` vs `fl_chart`)**
   - The 30-day spending trend line chart (`ExpensesScreen`) and the Weekly / Category Breakdown column charts (`ReportsScreen`) use Vico `2.5.1` (`compose-m3`) instead of `fl_chart`.
   - The Category Breakdown donut chart (`ExpensesScreen`) is implemented directly with Compose `Canvas` (center hole, 2.5° slice gaps, percentage labels, top-6 legend).
   - Interactive hover tooltips on trend/bar charts were omitted in this baseline Vico integration because Vico v2 uses a different marker/popup model than `fl_chart`'s built-in touch tooltip; data values remain visible in the stat cards, legend, and grouped lists.

2. **CSV Export (`SAF CreateDocument` / `MediaStore.Downloads` vs `path_provider`)**
   - Android scoped storage replaces direct writes into an arbitrary app documents path with `ActivityResultContracts.CreateDocument("text/csv")` (Storage Access Framework) plus a `MediaStore.Downloads` (`Downloads/Flowraa/`) helper in `ExportService.saveCsvToDeviceStorage`.
   - Output filenames are renamed to `flowraa_expenses_<label>.csv` and `flowraa_tasks_<label>.csv` with identical column headers and RFC 4180 escaping.

3. **Study Lock Bridge (Direct Kotlin + `StateFlow`/Room vs `MethodChannel`)**
   - All `MethodChannel` calls between Dart and Kotlin were replaced by direct Kotlin calls in `StudyLockRepository` observing `StudyLockManager.liveState` (`StateFlow`) and persisting sessions/attempts directly into Room via `FlowraaEntryPoint`.
   - In addition, `StudyLockScreen` History cards now expand on tap to display recorded `study_lock_attempts` logs from the database, and the Blocked Apps tab exposes a `Reset Defaults` button matching `StudyLockRepository.resetDefaultBlockedApps()`.

4. **Background Notification Actions & Alarm Rescheduling (`AlarmManager` + `BroadcastReceiver` vs `flutter_local_notifications`)**
   - `Start Now`, `Snooze 10m`, and `Done` actions are executed directly inside `NotificationActionReceiver` using `goAsync()` so they update Room and reschedule/cancel alarms without launching the app UI.
   - `RescheduleAlarmsReceiver` listens for `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED`, `QUICKBOOT_POWERON`, `com.htc.intent.action.QUICKBOOT_POWERON`, `TIMEZONE_CHANGED`, `TIME_SET`, and `LOCALE_CHANGED`. `FlowraaApplication.onCreate()` also ensures channels exist and reschedules future active tasks on startup.
   - Preserved notification channel IDs (`study_alerts_v2`, `task_alarm_alerts_v2`, `study_lock_prompt_v1`, `study_lock_active_v1`) and notification ID offsets (`+100_000`, `+200_000`, `8881`, `8882`).

5. **Preferences Migration (`SharedPreferences` vs `shared_preferences`)**
   - App settings are stored in `flowra_settings_prefs` using the exact protected keys (`onboarding_complete`, `currency_symbol`, `currency_code`, `monthly_budget`, `theme_mode`, `astryx_theme_preset`, `pre_alert_enabled`, `pre_alert_minutes`, `show_next_task_notif`, `user_name`, `user_role`, `study_lock_master_enabled`).
   - On first launch, `SettingsManager` performs a one-time import from `FlutterSharedPreferences` (stripping `flutter.` prefixes and decoding Flutter's Base64-prefixed double values).

6. **Database Migration (`Room 2.8.5` v4 vs `sqflite` v3)**
   - Keeps protected database filename `flowra.db` and `timecash.db` copy fallback.
   - Upgrades `version = 4` with `MIGRATION_1_4`, `MIGRATION_2_4`, and `MIGRATION_3_4` to align legacy `sqflite` column nullability/defaults/indexes with Room's schema validator while preserving all existing user rows.

7. **Fonts & Localization (`res/font/` & `java.time` vs `google_fonts`, `timezone`, `intl`)**
   - Static `.ttf` weights for `Figtree`, `DM Sans`, `Montserrat`, and `Outfit` are bundled inside `app/src/main/res/font/` so typography works 100% offline.
   - All date/time formatting and recurrence calculations use `java.time`.

8. **Version Display (`BuildConfig`)**
   - `AppVersionInfo` reads `versionName` (`1.0.0`) and `versionCode` (`4`) strictly from `BuildConfig`. Settings, About dialog, and Donation footer display `"Version 1.0.0"` cleanly without internal build numbers.

9. **Repository URL & Release Metadata**
   - New repository links in `AppConstants.GITHUB_REPO_URL`, `README.md`, `tools/release.ps1`, and the new `"line": "native"` entry in `releases/releases.json` use `https://github.com/Itzjay169/Flowraa_App` per the user's push instruction. Legacy v1.0.0–v1.2.0 entries in `releases/releases.json` keep their original `apkFileName`, `downloadUrl`, and `githubReleaseUrl` unchanged with `"line": "legacy"`.
   - `git tag` was intentionally **not** run because tag `v1.0.0` exists on the legacy Flutter release line.

10. **Working-Tree `LICENSE` Removal**
    - The pre-existing working-tree deletion of `LICENSE` and removal of the MIT License claim in `README.md` (present in both `Flowraa_app` and `Flowraa_Web`) were preserved without reverting.

11. **Signing Fallback & Verification Environment**
    - `app/build.gradle.kts` validates `key.properties` and the keystore at configuration time without printing or modifying them, and falls back to debug signing when unavailable.
    - On Windows, Gradle JVM invocations require `-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT` and explicit `JAVA_HOME` (JDK 21) due to the local machine environment; bytecode targets remain JDK 17 (`JavaVersion.VERSION_17` / `JvmTarget.JVM_17`).
