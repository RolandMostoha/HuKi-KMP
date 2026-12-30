# App Store / Play Store screenshots

Each screenshot is one store asset: a map camera framing plus the simulated GPS
position for the location puck, plus the UI state (theme + open sheet) to show.

## Automated scenes

One command sets a scene up and captures it, in both languages by default:

```bash
tools/scripts/ios_screenshot_scene.sh <scene> [en|hu|both] [--setup-only] [simulator-udid]
tools/scripts/android_screenshot_scene.sh <scene> [en|hu|both] [--setup-only] [emulator-serial]
```

- Device side (`tools/screenshots/scenes.sh`): demo status bar, theme and simulated location per scene, then the
  app language (only the app's, the system language stays).
- **Demo status bar**: iOS `simctl status_bar override` (9:41). Android uses SystemUI's own demo mode only:
  Developer options on → System UI demo mode → "Enable demo mode" + "Show demo mode" (the
  `sysui_demo_allowed` / `sysui_tuner_demo_on` settings). No manual `com.android.systemui.demo` overrides of the
  clock, network, battery or notifications: they conflict with it. Dismiss leftover notifications (e.g. "Set a
  screen lock") by hand, demo mode keeps their icons.
- App side (`ScreenshotScene` in shared code): the debug app launched with `screenshotScene <id>` opens the scene's
  feature and fits the camera to the scene's bounds, so one scene frames the same area on every screen. Tune the
  framing by editing the bounds, not per device.
- Capture: every active display, saved to `raw/<device>/<prefix>_store_screenshot_[X]_[EN/HU].png` (gitignored: move a
  finished set to Google Drive next to its AppMockUp exports). A switched-off
  display (folded inner screen) is skipped.

| Device                         | Folder / prefix                            |
|--------------------------------|--------------------------------------------|
| iPhone                         | `iphone/iOS`                               |
| iPad                           | `ipad/iPad`                                |
| iPhone Duo closed / open       | `duo_closed/iPhoneDuo_closed`, `duo_open/iPhoneDuo_open` |
| Android phone                  | `android/Android`                          |
| Android tablet                 | `android_tablet/Android_tablet`            |
| Pixel Fold cover (folded)      | `android_fold_outer/Android_fold_outer`    |
| Play foldable (`foldable_1_1`, `foldable_4_3` AVDs) | `android_foldable/Android_foldable_[1x1/4x3/10x16/16x10]` |

The iPhone Duo gets every scene on both screens (AppMockUp takes one device per file), from two simulators: one kept
folded, one unfolded. The Pixel Fold only on its folded cover screen (`adb -s <serial> emu fold`). Maestro taps don't reach the Duo cover screen.

Google Play's foldable section (required for new apps and updates from April 2027) needs at least one exact 1:1
inner, 4:3 inner and 10:16 outer screenshot, 3 to 8 in all, 16:10 outer optional
([guide](https://developer.android.com/google/play/requirements/screenshots-android-cli)). The `foldable_1_1`
(2106x2106, unfolded) and `foldable_4_3` (2688x2016 unfolded, 1260x2016 folded) AVDs have exactly those screens:
capture 1:1 unfolded on the first, 4:3 unfolded and 10:16 folded on the second (`adb -s <serial> emu fold` / `unfold`).
Other sizes from these emulators are skipped.

`--setup-only` leaves the scene open for a manual touch-up: the debug camera panel opens by tapping the map scale
bar (`FeatureFlags.DEBUG_CAMERA_PANEL_ENABLED`) and moves the camera to a typed `lat,lon,zoom`.

### Scene options (`ScreenshotScene`)

- `bounds`: the area the camera fits. The scene is framed once the map reports its layout (`MapLayoutChanged`), so
  the framing knows whether the sheets sit in a bottom sheet or in the side panel.
- `compactBounds`: replaces `bounds` in the bottom sheet layout, where a tall sheet leaves little map. A box smaller
  than the content zooms in, the content then reaches into the sheet's top and side padding.
- `cameraPadding`: the `ContentPadding` the fit keeps clear, e.g. `MAP_GPX` above the GPX sheet.
- `gpx`: opens the GPX the script passes (`SCENE_GPX` in `scenes.sh`), with its sheet and distance labels on or off.
- `routePlanner`: restores the Route Planner with its stops. The first stop uses the planner's `my_location` id, and
  the last waypoint is the planner's empty "add stop" slot. The planner fits the route itself once it arrives.
- `landscapes` + `showsSheetInSidePanel`: restores Landscapes with a selection; in the side panel layout the
  Landscapes list opens next to the map, the bottom sheet stays hidden.
- `offlineAreaFrame`: opens the offline area drawing with this frame. At `MAX_EDGE` the drawn area is exactly `bounds`,
  so keep `bounds` square on the map.
- No location puck: put the scene's location in `scenes.sh` outside the frame (scenes 3, 5 and 6).

## Store files

- Location (iOS): `iosApp/fastlane/screenshots/en-US/` and `iosApp/fastlane/screenshots/hu/` — this is
  the `deliver` layout, so these files ARE the App Store assets; there is no copy/sync step. `deliver`
  infers the device class from pixel size (iPhone 6.3" = 1206x2622, iPad 13" = 2064x2752) and orders
  screenshots by filename, so keep the numeric prefix.
- iPhone Duo (fastlane ≥ 2.241.1): closed 1398x2034 and open 2853x2007 (or 2007x2853) both go into the one
  `APP_IPHONE_DUO` set, 10 screenshots at most, ordered by filename: `iPhoneDuo_store_screenshot_1` is the closed
  screen, 2–6 the open one.
- The AppMockUp `.mockup` design sources that produce those PNGs live in `tools/screenshots/appmockup/`. Commit them only
  with a finished screenshot set: every saved version adds its full size (9–20 MB) to the repo.
- The raw captures live in Google Drive (`HuKi/App Store Screenshots <yyyy> <MM>/`), not in git: they are gitignored.
- Android tablet: `composeApp/fastlane/metadata/android/<locale>/images/tenInchScreenshots/` (`1_en-US.png` …),
  uploaded with the listing like `phoneScreenshots/`.
- Android foldable: `composeApp/fastlane/metadata/android/<locale>/images/foldableScreenshots/`, in store order, like the
  iPhone Duo set and with each of Play's required ratios: `1` the 10:16 cover screen and `2` the 1:1 inner screen, both
  scene 1, then `3`–`6` the 4:3 inner screen (scenes 2–5). Uploaded by hand in Play Console: neither fastlane nor the Play
  API has a foldable image type yet, so supply skips the folder.

## Framing Android tablet and foldable screenshots

AppMockUp has no proper Pixel Tablet / Fold devices, so these are framed by a script instead:
`tools/python/frame_play_screenshots.py` puts each raw capture into Google's official Pixel frame and onto the usual
HuKi background, with the phone screenshot's title above it.

1. Capture every scene on the `Pixel_Tablet`, `foldable_1_1` and `foldable_4_3` emulators (`android_screenshot_scene.sh`,
   see above). For the cover screen, fold `foldable_4_3` (`adb -s <serial> emu fold`) and capture scene 1 only. Check
   the status bar: after a fold, SystemUI may drop demo mode on the cover screen (real clock, VPN / satellite icons).
   Switch Developer options → System UI demo mode off and on again (`adb shell am start -a
   com.android.settings.action.DEMO_MODE` opens it), then recapture.
2. Copy `tools/screenshots/raw/android_tablet/` and `android_foldable/` to the Drive folder's `raw/`.
3. Render, with Pillow (`python3 -m venv <dir> && <dir>/bin/pip install pillow`):
   `<dir>/bin/python tools/python/frame_play_screenshots.py "<drive>/raw" "<drive>/play_framed"`
4. Copy `play_framed/tablet/` into `tenInchScreenshots/` (renamed `<scene>_<locale>.png`) and the foldable set into
   `foldableScreenshots/` (see Store files), then upload the foldable ones in Play Console in that order.

| Output | Frame (Android Studio `device-art-resources`) | Background | Size |
|---|---|---|---|
| Tablet | `pixel_tablet`, bezel recoloured near-black | `huki_app_store_wide_bg.png` | 2560x1440 (16:9) |
| Foldable inner 1:1 | `pixel_10_pro_fold/default` | `huki_app_store_bg_ipad_2048x2732.png` | 2160x2160 |
| Foldable inner 4:3 | `pixel_fold/default` | same, cropped higher (`bg_y=0.45`) | 2880x2160 |
| Foldable cover 10:16 | `pixel_fold/closed`, scene 1 only, no title | same | 1350x2160 |

How it works:
- Frames: Android Studio ships Google's frames in `Android Studio.app/Contents/plugins/android/resources/device-art-resources/<device>/`:
  `back.webp` (the bezel, transparent screen hole), `mask.webp` (opaque only outside the rounded screen corners, drawn
  over the capture) and `layout` (screen size and its offset in `back.webp`). Set `ANDROID_STUDIO` if Studio is
  elsewhere than `~/Applications` or `/Applications`.
- Aspect ratio: the Fold screens don't match Play's exact 1:1 / 4:3 / 10:16 captures. Instead of cropping the capture,
  the script widens (or heightens) the frame by repeating its two flattest bezel columns (rows), so the whole
  capture shows.
- Title: SF Pro Display Medium, white, 7.5% of the short side, on a fixed baseline from the font size (not the glyphs),
  so accents and descenders never move the title or the device: every screenshot of a set lines up in both languages.
- Device: fitted below the title into 90% of the width, with a soft drop shadow.
- Play limits: every output is under 8 MB as PNG.

---

## Screenshot — Default map - Dunakanyar

- Automated: scene `1`, `ScreenshotScene.DANUBE_BEND`
- light mode, default opened app state, no sheet
- Location: 47.78951,18.93471

---

## Screenshot — Navigation

- Automated: scene `2`, `ScreenshotScene.NAVIGATION`
- dark mode
- GPX [dobogoko.gpx](gpx/dobogoko.gpx) (307 m footpath route from the location puck), sheet hidden, all distance
  labels on, so the end shows "307 m · 5 min" and the start shows "Start"
- Location: 47.71755,18.89761 (Dobogókő)
- Not automated: the old setup temporarily increased marker, location puck and info window sizes; skipped on purpose

---

## Screenshot — GPX tracks

- Automated: scene `3`, `ScreenshotScene.GPX_TRACKS`
- light mode
- [tihanyi_kortura.gpx](../gpx/tihanyi_kortura.gpx) opened with its sheet, `MAP_GPX` camera padding
- `compactBounds` zooms in on the bottom sheet layout, `bounds` fits the whole loop next to the side panel
- No location puck: location in Budapest (47.49791,19.04023)

---

## Screenshot — Route Planner

- Automated: scene `4`, `ScreenshotScene.ROUTE_PLANNER`
- light mode
- Route Planner, On Trails, My location → Rám-hegy, `MAP_ROUTE_PLANNER` camera padding; the planner fits the route
- Location: 47.71755,18.89761 (Dobogókő). The Android script waits for the emulator to report it: a previous scene's
  location further than 25 km from Rám-hegy makes the planner drop "My location"

---

## Screenshot — Destinations

- Automated: scene `5`, `ScreenshotScene.DESTINATIONS`
- light mode
- Landscapes: Börzsöny selected, Csóványos destination selected (info window)
- Bottom sheet layout: no sheet. Side panel layout: the Landscapes list opens next to the map
  (`showsSheetInSidePanel`)
- No location puck: location in Debrecen (47.53160,21.62730)

---

## Screenshot — Offline maps

- Automated: scene `6`, `ScreenshotScene.OFFLINE_MAPS`
- light mode
- Offline area drawing around Badacsony (33 km²) with the largest frame, `MAP_OFFLINE_AREA_DRAW` camera padding
- Download sheet open with Outdoors and Hiking trails selected (~4.8 MB), download not started
- Needs internet for the download sizes. Capture on a device that already has an offline area elsewhere:
  the first download also counts Mapbox's one-time packs (~62 MB instead of ~4.8 MB)
- No location puck: location in Budapest (47.49791,19.04023), about 105 m above sea level on the Android altitude label

---

## Screenshot — OKT

- Not automated, skipped for now
- OKT 17 opened, Törökmező turistaház stamp selected

|          | Lat/Long/Zoom     |
|----------|-------------------|
| Camera   | TBD               |
| Location | 47.80728,18.94138 |

## Video demo

Pre-requisites:

- Debug build (the camera panel opens from the scale bar)
- MAP_FOLLOW_ANIM_DURATION: Duration = 1000.milliseconds
- Scene #1 is set
- No debug panel is shown
- Dark mode is ON
- Julianus_kilátótorony.gpx is imported so it's available from recents
