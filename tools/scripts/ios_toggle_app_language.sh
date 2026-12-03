#!/bin/bash
# Toggles only HuKi's per-app language between Hungarian (hu-HU) and English (en-US) on the booted
# iOS simulator, like Settings → HuKi → Language. Writes AppleLanguages to the app's own preferences file
# in its data container and relaunches the app: no reboot, so the status bar override and location stay.

bundle="hu.mostoha.mobile.ios.huki"

DEV=$(xcrun simctl list devices | grep "(Booted)" | awk -F '[()]' '{print $2}' | head -1)
if [ -z "$DEV" ]; then
  echo "No booted simulator found."
  exit 1
fi

# `defaults write <bundle id>` would land in the simulator's shared preferences, which the sandboxed app never reads
prefs="$(xcrun simctl get_app_container "$DEV" "$bundle" data)/Library/Preferences/$bundle"

current=$(xcrun simctl spawn "$DEV" defaults read "$prefs" AppleLanguages 2>/dev/null | sed -n '2p' | grep -oE '[A-Za-z-]+' | head -1)
if [ -z "$current" ]; then
  current=$(xcrun simctl spawn "$DEV" defaults read -g AppleLanguages 2>/dev/null | sed -n '2p' | grep -oE '[A-Za-z-]+' | head -1)
fi

if [[ "$current" == hu* ]]; then
  language="en-US"
  label="English (en-US)"
else
  language="hu-HU"
  label="Hungarian (hu-HU)"
fi

xcrun simctl terminate "$DEV" "$bundle" >/dev/null 2>&1
xcrun simctl spawn "$DEV" defaults write "$prefs" AppleLanguages -array "$language"
xcrun simctl launch "$DEV" "$bundle" >/dev/null 2>&1

echo "HuKi language set to $label"
