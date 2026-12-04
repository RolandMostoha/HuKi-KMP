#!/bin/bash
# Sets up a store screenshot scene on an iOS simulator and captures it: demo status bar, theme, simulated
# location and app language, then launches the debug app with `screenshotScene <id>`, which restores the
# scene's camera and feature. Captures every active display (both screens of the iPhone Duo) into
# tools/screenshots/raw/<device>/.
#
# Usage:
#   tools/scripts/ios_screenshot_scene.sh <scene> [en|hu|both] [--setup-only] [simulator-udid]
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

BUNDLE_ID="hu.mostoha.mobile.ios.huki"
RAW_DIR="${RAW_DIR:-$REPO_ROOT/tools/screenshots/raw}"
WAIT="${WAIT:-10}"
# A switched-off display (the folded Duo's inner screen) captures as a black image of ~100 KB
MIN_SCREENSHOT_BYTES=300000

scene="${1:-}"
if [ -z "$scene" ]; then
  sed -n '6,9p' "$0"
  exit 1
fi
shift
languages=""
capture=1
DEV=""
for arg in "$@"; do
  case "$arg" in
    en|hu|both) languages="$arg" ;;
    --setup-only) capture=0 ;;
    *) DEV="$arg" ;;
  esac
done
if [ -z "$languages" ]; then
  if [ "$capture" = 1 ]; then languages="both"; else languages="en"; fi
fi
languages="$(scene_languages "$languages")"
scene_config "$scene"

if [ -z "$DEV" ]; then
  DEV="$(xcrun simctl list devices booted \
    | grep -oE '[0-9A-Fa-f]{8}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{4}-[0-9A-Fa-f]{12}' | head -1 || true)"
fi
if [ -z "$DEV" ]; then
  echo "No booted simulator found."
  exit 1
fi
DEVICE_NAME="$(xcrun simctl list devices | grep "$DEV" | sed -E 's/ *\(.*//; s/^ *//' | head -1)"
echo "Scene $scene on $DEVICE_NAME ($DEV): $SCENE_THEME, location $SCENE_LOCATION"

xcrun simctl status_bar "$DEV" override \
  --time "9:41" \
  --dataNetwork wifi --wifiMode active --wifiBars 3 \
  --cellularMode active --cellularBars 4 \
  --batteryState charged --batteryLevel 100
xcrun simctl ui "$DEV" appearance "$SCENE_THEME"
xcrun simctl location "$DEV" set "$SCENE_LOCATION"

DATA_DIR="$(xcrun simctl get_app_container "$DEV" "$BUNDLE_ID" data)"
# The app's own preferences file, as Settings → HuKi → Language writes it
PREFS="$DATA_DIR/Library/Preferences/$BUNDLE_ID"
launch_args=(screenshotScene "$scene")
if [ -n "$SCENE_GPX" ]; then
  # Inside the app's sandbox, so the app can read it; the app keeps its own copy in the GPX collection
  mkdir -p "$DATA_DIR/tmp"
  cp "$REPO_ROOT/$SCENE_GPX" "$DATA_DIR/tmp/$(basename "$SCENE_GPX")"
  launch_args+=(screenshotGpx "$DATA_DIR/tmp/$(basename "$SCENE_GPX")")
fi

# Prints "<folder>/<file prefix>" for a display: "primary" or the secondary display's name
target_for_display() {
  case "$DEVICE_NAME" in
    *Duo*)
      if [ "$1" = "primary" ]; then echo "duo_outer/iPhoneDuo_outer"; else echo "duo_inner/iPhoneDuo_inner"; fi ;;
    *iPad*) echo "ipad/iPad" ;;
    *) echo "iphone/iOS" ;;
  esac
}

capture_displays() {
  local lang_suffix="$1" tmp displays id name target file
  tmp="$(mktemp -d)"
  # A single-display simulator captures without --display, a multi-display one lists its displays instead
  if displays="$(xcrun simctl io "$DEV" screenshot "$tmp/probe.png" 2>&1)"; then
    displays="0 primary"
  else
    displays="$(echo "$displays" | sed -nE 's/.*--display=([0-9]+) +([^ ]+) \(([^)]*)\).*/\1 \3/p')"
  fi
  while read -r id name; do
    target="$(target_for_display "$name")"
    if [ "$id" = "0" ]; then
      mv "$tmp/probe.png" "$tmp/display.png"
    else
      xcrun simctl io "$DEV" screenshot --display="$id" "$tmp/display.png" >/dev/null 2>&1
    fi
    if [ "$(stat -f%z "$tmp/display.png")" -lt "$MIN_SCREENSHOT_BYTES" ]; then
      echo "  skipped display $name: switched off"
      continue
    fi
    file="$RAW_DIR/${target}_store_screenshot_${scene}_${lang_suffix}.png"
    mkdir -p "$(dirname "$file")"
    mv "$tmp/display.png" "$file"
    echo "  saved ${file#"$REPO_ROOT"/}"
  done <<< "$displays"
  rm -rf "$tmp"
}

for lang in $languages; do
  case "$lang" in
    en) locale="en-US"; suffix="EN" ;;
    hu) locale="hu-HU"; suffix="HU" ;;
  esac
  echo "Language: $locale"
  xcrun simctl terminate "$DEV" "$BUNDLE_ID" >/dev/null 2>&1 || true
  xcrun simctl spawn "$DEV" defaults write "$PREFS" AppleLanguages -array "$locale"
  xcrun simctl launch "$DEV" "$BUNDLE_ID" "${launch_args[@]}" >/dev/null
  if [ "$capture" = 1 ]; then
    sleep "$WAIT"
    capture_displays "$suffix"
  fi
done
