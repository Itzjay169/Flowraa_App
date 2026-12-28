#!/usr/bin/env bash
# Run by .github/workflows/emulator-test.yml on a booted google_apis emulator.
#   1. Study Lock blocks an app with no AccessibilityService, and never blocks Settings.
#   2. The robot crawler of pierridotite/mobile-agent-testers taps through the app (no AI model, no key).
#   3. Crashes, ANRs and accessibility notes go to results/summary.txt.
# Usage: bash tools/emulator_test.sh <debug apk> [checkout of mobile-agent-testers]
set -uo pipefail
APK=$1
TESTERS=$(cd "${2:-.testers}" && pwd)
PKG=com.flowra.flowra
RESULTS=$PWD/results
SUMMARY=$RESULTS/summary.txt
mkdir -p "$RESULTS"
: > "$SUMMARY"
failed=0

note() { echo "$1" | tee -a "$SUMMARY"; }
fail() { note "FAIL: $1"; failed=1; }
top_activity() { adb shell dumpsys activity activities | grep -m1 -E 'topResumedActivity|mResumedActivity'; }
study_lock() { adb shell am broadcast --include-stopped-packages -n "$PKG/.StudyLockActionReceiver" -a "$PKG.$1" "${@:2}" >/dev/null; }

adb wait-for-device
adb install -r -g "$APK" || { fail "the APK did not install"; exit 1; }
adb logcat -G 16M
adb logcat -c

# 1. Study Lock. Root lets the test write the block list and send the same
#    broadcast as the "Accept & Start Study Lock" notification button.
adb root >/dev/null && adb wait-for-device
adb shell appops set $PKG GET_USAGE_STATS allow
adb shell appops set $PKG SYSTEM_ALERT_WINDOW allow
cat > "$RESULTS/prefs.xml" <<'XML'
<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
  <set name="key_blocked_packages">
    <string>com.android.chrome</string>
    <string>com.android.settings</string>
  </set>
</map>
XML
# run-as works because this is a debug build; the file gets the app's own owner and label.
adb shell "run-as $PKG sh -c 'mkdir -p shared_prefs && cat > shared_prefs/flowra_study_lock_prefs.xml'" < "$RESULTS/prefs.xml" \
  || fail "could not write the block list"

study_lock ACTION_ACCEPT_STUDY_LOCK --ei duration_minutes 3 --es task_title CI
sleep 5
if adb shell pm path com.android.chrome >/dev/null 2>&1; then
  adb shell monkey -p com.android.chrome -c android.intent.category.LAUNCHER 1 >/dev/null 2>&1
  sleep 6
  seen=$(top_activity)
  case "$seen" in
    *StudyLockOverlayActivity*) note "PASS: a blocked app is covered by the Study Lock screen" ;;
    *) fail "a blocked app was not covered. In front: $seen" ;;
  esac
else
  note "SKIP: this image has no Chrome, so blocking was not tested"
fi
adb shell input keyevent KEYCODE_HOME
sleep 2
adb shell am start -a android.settings.SETTINGS >/dev/null
sleep 5
seen=$(top_activity)
case "$seen" in
  *com.android.settings*) note "PASS: Settings is not blocked, even when listed" ;;
  *) fail "Settings did not stay in front: $seen" ;;
esac
study_lock ACTION_END_STUDY_LOCK
adb shell input keyevent KEYCODE_HOME
adb shell appops set $PKG GET_USAGE_STATS default
adb shell appops set $PKG SYSTEM_ALERT_WINDOW default

# 2. Robot crawl, with large text (the "anna" persona's font size).
adb shell settings put system font_scale 1.3
export ECR_REAL_ADB=$(command -v adb)
(cd "$TESTERS" && PATH="$TESTERS/scripts/android/shim:$PATH" timeout 1200 \
  python3 scripts/android/crawl.py "$RESULTS/crawl" --app-id $PKG --persona anna --minutes 10) \
  || note "WARN: the crawler stopped early (see the job log)"

# 3. Crashes, freezes, and screens with unlabeled or tiny (under 48 dp) controls.
adb logcat -d -b crash > "$RESULTS/crash.log"
adb logcat -d > "$RESULTS/logcat.txt"
if grep -q "Process: $PKG" "$RESULTS/crash.log"; then fail "the app crashed, see crash.log"; else note "PASS: no crash"; fi
if grep -q "ANR in $PKG" "$RESULTS/logcat.txt"; then fail "the app stopped responding (ANR)"; else note "PASS: no ANR"; fi
python3 - "$TESTERS" "$RESULTS" <<'PY' | tee -a "$SUMMARY"
import glob, re, subprocess, sys, xml.etree.ElementTree as ET
testers, results = sys.argv[1:3]
sys.path.insert(0, testers + "/scripts")
import a11y
def wm(what):
    return subprocess.check_output(["adb", "shell", "wm", what], text=True)
dpi = int(re.findall(r"\d+", wm("density"))[-1])
w, h = map(int, re.findall(r"(\d+)x(\d+)", wm("size"))[-1])
screens = sorted(glob.glob(results + "/crawl/**/*.xml", recursive=True))
found = {}
for f in screens:
    line = a11y.android(ET.parse(f).getroot(), dpi, w, h)
    if line:
        found.setdefault(line, f[len(results) + 1:])
print(f"Screens read: {len(screens)}. Accessibility notes: {len(found)}")
for line, f in list(found.items())[:40]:
    print(f"  {f}: {line}")
PY

[ -n "${GITHUB_STEP_SUMMARY:-}" ] && { echo '```'; cat "$SUMMARY"; echo '```'; } >> "$GITHUB_STEP_SUMMARY"
exit $failed
