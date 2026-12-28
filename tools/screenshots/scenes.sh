#!/bin/bash
# Device-side setup of the store screenshot scenes, sourced by ios_screenshot_scene.sh and
# android_screenshot_scene.sh. The app-side state (camera, open feature) is `ScreenshotScene` in shared code.

# Sets SCENE_LOCATION ("lat,lon" of the simulated GPS), SCENE_THEME (light | dark) and SCENE_GPX (the repo path
# of the GPX the scene opens, or empty) for scene $1. SCENE_ALTITUDE (Android only, or empty) is in meters above the
# WGS84 ellipsoid, as GPS reports it: about 43 m more in Hungary than the height above sea level the app shows.
scene_config() {
  SCENE_GPX=""
  SCENE_ALTITUDE=""
  case "$1" in
    1) SCENE_LOCATION="47.78951,18.93471"; SCENE_THEME="light" ;;
    2) SCENE_LOCATION="47.71755,18.89761"; SCENE_THEME="dark"; SCENE_GPX="tools/screenshots/gpx/dobogoko.gpx" ;;
    # No location puck in this scene: the simulated location is in Budapest, outside the frame
    3) SCENE_LOCATION="47.49791,19.04023"; SCENE_THEME="light"; SCENE_GPX="tools/gpx/tihanyi_kortura.gpx" ;;
    4) SCENE_LOCATION="47.71755,18.89761"; SCENE_THEME="light" ;;
    # No location puck: the simulated location is in Debrecen, outside the frame
    5) SCENE_LOCATION="47.53160,21.62730"; SCENE_THEME="light" ;;
    # No location puck: the simulated location is in Budapest, outside the frame
    6) SCENE_LOCATION="47.49791,19.04023"; SCENE_THEME="light"; SCENE_ALTITUDE="148" ;;
    *) echo "Unknown screenshot scene: $1" >&2; return 1 ;;
  esac
}

# Prints the language list for "en", "hu" or "both".
scene_languages() {
  case "$1" in
    en) echo "en" ;;
    hu) echo "hu" ;;
    both) echo "en hu" ;;
    *) echo "Unknown language: $1 (en | hu | both)" >&2; return 1 ;;
  esac
}
