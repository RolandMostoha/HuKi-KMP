#!/bin/bash
# Sets up a store screenshot scene on an Android emulator and captures it: demo status bar, theme, simulated
# location and app language, then launches the debug app with `--ei screenshotScene <id>`, which restores the
# scene's camera and feature. Captures into tools/screenshots/raw/<device>/: phone, tablet, the Pixel Fold's cover
# screen, or the Google Play foldable_1_1 / foldable_4_3 emulators by aspect ratio (`adb emu fold` / `unfold`).
#
# Usage:
#   tools/scripts/android_screenshot_scene.sh <scene> [en|hu|both] [--setup-only] [emulator-serial]
#     en|hu|both    languages to capture, default: both (--setup-only: en)
#     --setup-only  set the scene up and launch the app, no capture
#
# Env overrides:
#   WAIT     seconds to wait for map tiles before capturing (default: 10)
#   RAW_DIR  capture folder (default: tools/screenshots/raw)

set -euo pipefail

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
# shellcheck source=../screenshots/scenes.sh
source "$REPO_ROOT/tools/screenshots/scenes.sh"

PACKAGE="hu.mostoha.mobile.android.huki.debug"
ACTIVITY="hu.mostoha.mobile.kmp.huki.MainActivity"
RAW_DIR="${RAW_DIR:-$REPO_ROOT/tools/screenshots/raw}"
WAIT="${WAIT:-10}"
MIN_SCREENSHOT_BYTES=300000

scene="${1:-}"
if [ -z "$scene" ]; then
  sed -n '7,10p' "$0"
  exit 1
fi
shift
languages=""
capture=1
SERIAL=""
for arg in "$@"; do
  case "$arg" in
    en|hu|both) languages="$arg" ;;
    --setup-only) capture=0 ;;
    *) SERIAL="$arg" ;;
  esac
done
if [ -z "$languages" ]; then
  if [ "$capture" = 1 ]; then languages="both"; else languages="en"; fi
fi
languages="$(scene_languages "$languages")"
scene_config "$scene"

if [ -z "$SERIAL" ]; then
  SERIAL="$(adb devices | awk '/^emulator-[0-9]+\tdevice$/ {print $1; exit}')"
fi
if [ -z "$SERIAL" ]; then
  echo "No running emulator found."
  exit 1
fi
adb_s() { adb -s "$SERIAL" "$@"; }
AVD_NAME="$(adb_s emu avd name | head -1 | tr -d '\r')"
echo "Scene $scene on $AVD_NAME ($SERIAL): $SCENE_THEME, location $SCENE_LOCATION"

# Developer options > System UI demo mode: "Enable demo mode" + "Show demo mode", SystemUI applies its demo status bar.
# Never add manual `com.android.systemui.demo` status bar overrides, they conflict with SystemUI's own demo mode.
in_demo_mode() {
  adb_s shell dumpsys activity service com.android.systemui/.SystemUIService DemoModeController \
    | grep -q "isInDemoMode=true"
}
enable_demo_mode() {
  local attempt
  adb_s shell settings put global development_settings_enabled 1
  adb_s shell settings put global sysui_demo_allowed 1
  for attempt in 1 2 3; do
    in_demo_mode && return 0
    # SystemUI only reacts to a change of "Show demo mode", and misses an off / on switched back to back
    adb_s shell settings put global sysui_tuner_demo_on 0
    sleep 2
    adb_s shell settings put global sysui_tuner_demo_on 1
    sleep 2
  done
  in_demo_mode || { echo "SystemUI demo mode did not turn on." >&2; exit 1; }
}
enable_demo_mode

if [ "$SCENE_THEME" = "dark" ]; then adb_s shell cmd uimode night yes; else adb_s shell cmd uimode night no; fi
adb_s shell pm grant "$PACKAGE" android.permission.ACCESS_FINE_LOCATION
adb_s shell pm grant "$PACKAGE" android.permission.ACCESS_COARSE_LOCATION
# geo fix takes longitude first, the altitude is optional
fix_location() { adb_s emu geo fix "${SCENE_LOCATION#*,}" "${SCENE_LOCATION%,*}" ${SCENE_ALTITUDE:+"$SCENE_ALTITUDE"} >/dev/null; }
# The app takes the last known location first: a previous scene's location would still be it
scene_latitude="$(printf '%.3f' "${SCENE_LOCATION%,*}")"
for attempt in 1 2 3 4 5 6 7 8 9 10; do
  fix_location
  sleep 1
  adb_s shell dumpsys location | grep -q "last location=Location\[fused ${scene_latitude}" && break
done

# Prints "<folder>/<file prefix>" for a screenshot of the given width and height
target_for_size() {
  case "$AVD_NAME" in
    foldable_*)
      # Google Play's foldable section takes only exact 1:1 and 4:3 inner, 10:16 and 16:10 outer screenshots
      if [ "$1" -eq "$2" ]; then echo "android_foldable/Android_foldable_1x1"
      elif [ $(($1 * 3)) -eq $(($2 * 4)) ]; then echo "android_foldable/Android_foldable_4x3"
      elif [ $(($1 * 16)) -eq $(($2 * 10)) ]; then echo "android_foldable/Android_foldable_10x16"
      elif [ $(($1 * 10)) -eq $(($2 * 16)) ]; then echo "android_foldable/Android_foldable_16x10"
      fi ;;
    *Fold*) echo "android_fold_outer/Android_fold_outer" ;;
    *Tablet*) echo "android_tablet/Android_tablet" ;;
    *) echo "android/Android" ;;
  esac
}

capture_screen() {
  local lang_suffix="$1" tmp display_ids id width height target file
  tmp="$(mktemp -d)"
  display_ids="$(adb_s shell dumpsys SurfaceFlinger --display-id | sed -nE 's/^Display ([0-9]+) .*/\1/p' | tr -d '\r')"
  for id in $display_ids; do
    # A foldable lists both screens: screencap needs the id, and the switched-off one captures as a tiny black image
    adb_s exec-out screencap -p -d "$id" > "$tmp/screen.png"
    if [ "$(stat -f%z "$tmp/screen.png")" -lt "$MIN_SCREENSHOT_BYTES" ]; then
      continue
    fi
    width="$(sips -g pixelWidth "$tmp/screen.png" | awk '/pixelWidth/ {print $2}')"
    height="$(sips -g pixelHeight "$tmp/screen.png" | awk '/pixelHeight/ {print $2}')"
    # Only the foldable's cover screen is used: its nearly square inner screen is skipped
    if [[ "$AVD_NAME" == *Fold* ]] && [ $((width * 10 / height)) -ge 8 ]; then
      echo "  skipped the unfolded inner screen: fold the emulator with \`adb -s $SERIAL emu fold\`"
      continue
    fi
    target="$(target_for_size "$width" "$height")"
    if [ -z "$target" ]; then
      echo "  skipped a ${width}x${height} screen: not a Google Play foldable aspect ratio"
      continue
    fi
    file="$RAW_DIR/${target}_store_screenshot_${scene}_${lang_suffix}.png"
    mkdir -p "$(dirname "$file")"
    mv "$tmp/screen.png" "$file"
    echo "  saved ${file#"$REPO_ROOT"/}"
  done
  rm -rf "$tmp"
}

launch_extras=(--ei screenshotScene "$scene")
if [ -n "$SCENE_GPX" ]; then
  # Streamed into the app's private cache, which only the app can read; it keeps its own copy in the GPX collection
  gpx_name="$(basename "$SCENE_GPX")"
  adb_s exec-in run-as "$PACKAGE" sh -c "cat > cache/$gpx_name" < "$REPO_ROOT/$SCENE_GPX"
  launch_extras+=(--es screenshotGpx "/data/user/0/$PACKAGE/cache/$gpx_name")
fi

for lang in $languages; do
  case "$lang" in
    en) locale="en-US"; suffix="EN" ;;
    hu) locale="hu-HU"; suffix="HU" ;;
  esac
  echo "Language: $locale"
  adb_s shell cmd locale set-app-locales "$PACKAGE" --locales "$locale"
  adb_s shell am force-stop "$PACKAGE"
  adb_s shell am start -n "$PACKAGE/$ACTIVITY" "${launch_extras[@]}" >/dev/null
  # The emulator reports a fix once: repeat it while the started app listens, so the location puck shows
  sleep 3
  fix_location
  if [ "$capture" = 1 ]; then
    sleep "$WAIT"
    enable_demo_mode
    capture_screen "$suffix"
  fi
done
