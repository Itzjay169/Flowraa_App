#!/usr/bin/env bash
# Flowraa Release Helper for Linux / macOS / Git Bash (Gradle)
set -euo pipefail

BUMP="patch"
NOTES=""
SKIP_BUILD="false"

while [[ $# -gt 0 ]]; do
  case "$1" in
    --bump)
      BUMP="$2"
      shift 2
      ;;
    --notes)
      NOTES="$2"
      shift 2
      ;;
    --skip-build)
      SKIP_BUILD="true"
      shift
      ;;
    *)
      echo "Unknown option: $1" >&2
      exit 1
      ;;
  esac
done

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
GRADLE_FILE="$REPO_ROOT/app/build.gradle.kts"

CURRENT_CODE="$(grep -E 'versionCode\s*=\s*[0-9]+' "$GRADLE_FILE" | head -n1 | grep -oE '[0-9]+')"
CURRENT_VERSION="$(grep -E 'versionName\s*=\s*"[^"]+"' "$GRADLE_FILE" | head -n1 | sed -E 's/.*"([^"]+)".*/\1/')"

IFS='.' read -r MAJOR MINOR PATCH <<< "$CURRENT_VERSION"
NEW_CODE="$CURRENT_CODE"
case "$BUMP" in
  major) MAJOR=$((MAJOR + 1)); MINOR=0; PATCH=0; NEW_CODE=$((CURRENT_CODE + 1)) ;;
  minor) MINOR=$((MINOR + 1)); PATCH=0; NEW_CODE=$((CURRENT_CODE + 1)) ;;
  patch) PATCH=$((PATCH + 1)); NEW_CODE=$((CURRENT_CODE + 1)) ;;
  none) ;;
  *) echo "Invalid --bump value: $BUMP (expected patch|minor|major|none)" >&2; exit 1 ;;
esac

NEW_VERSION="${MAJOR}.${MINOR}.${PATCH}"
echo "Flowraa release: ${CURRENT_VERSION} (${CURRENT_CODE}) -> ${NEW_VERSION} (${NEW_CODE})"

if [[ "$BUMP" != "none" ]]; then
  sed -i.bak -E "s/versionCode = [0-9]+/versionCode = ${NEW_CODE}/" "$GRADLE_FILE"
  sed -i.bak -E "s/versionName = \"[^\"]+\"/versionName = \"${NEW_VERSION}\"/" "$GRADLE_FILE"
  rm -f "${GRADLE_FILE}.bak"
fi

if [[ "$SKIP_BUILD" != "true" ]]; then
  (cd "$REPO_ROOT" && ./gradlew assembleRelease --no-daemon --console=plain)
  BUILT_APK="$REPO_ROOT/app/build/outputs/apk/release/app-release.apk"
  OUT_APK="$REPO_ROOT/releases/Flowraa-v${NEW_VERSION}.apk"
  cp "$BUILT_APK" "$OUT_APK"
  if command -v sha256sum >/dev/null 2>&1; then
    SHA256="$(sha256sum "$OUT_APK" | awk '{print $1}')"
  else
    SHA256="$(shasum -a 256 "$OUT_APK" | awk '{print $1}')"
  fi
  echo "Built: $OUT_APK (SHA-256: $SHA256)"
  echo "Notes: ${NOTES:-Maintenance and stability improvements.}"
fi

echo "Done! Update CHANGELOG.md / releases/releases.json if needed and create a git tag manually."
