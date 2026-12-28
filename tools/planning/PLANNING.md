# HuKi-KMP — Plan Board

## Legend

| Status | Meaning                     |
|--------|-----------------------------|
| `[ ]`  | Not started                 |
| `[R]`  | Required for Next Release   | 
| `[~]`  | In progress                 |
| `[x]`  | Done                        |
| `[-]`  | Cancelled / deprioritized   |
| `[?]`  | Questionable / spike needed |

---

## Most important features in HuKi

1. Map, text visibility
2. My location, GPS accuracy, navigating in trails, battery consumption
3. Layers (especially hiking Layer)
4. Search for places
5. Place Details
6. GPX
7. Route planner
8. Support / Billing
9. Destinations - Locally stored POIs (Peaks, Waterfalls, Valleys etc.)
10. OKT/AKT/RPDDK routes
11. Landscapes
12. Place Category search (peaks, rivers, caves etc.)

## Backlog

### General / Design / tech tasks

| Status | Feature                                                                                                                                                                                                                                                                                                                                                                                                                                |
|--------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | App store header picture/video (optional)                                                                                                                                                                                                                                                                                                                                                                                              |
| `[ ]`  | iOS: `LayoutMode.usesSidePanel` from the measured window width, not size classes (Apple's iPhone Duo guidance). Today it is `isLandscape` (vertical size class compact) or `isPad` (both regular); the measured map size (`isLandscapeViewport`) only drives camera padding. Size classes flip at fixed points, so resizing (Split View, Stage Manager, iPhone Mirroring) can show a panel in a narrow window or a sheet in a wide one |
| `[ ]`  | iOS: iPhone Duo pass in Xcode 27.1+ Device Hub: resize extremes, Split View, folded poses, cover display                                                                                                                                                                                                                                                                                                                               |
| `[ ]`  | iOS: App Store featuring nomination, "optimized for iPhone Duo, including support for all device poses"                                                                                                                                                                                                                                                                                                                                |
| `[ ]`  | App store preview video (optional)                                                                                                                                                                                                                                                                                                                                                                                                     |
| `[ ]`  | Distribution cert expires **2027-08-20** → re-export `.p12` and update the secret (or migrate to `match` then)                                                                                                                                                                                                                                                                                                                         |
| `[ ]`  | SwiftUi previews don't work atm, because of Mapbox startup init breaks it                                                                                                                                                                                                                                                                                                                                                              |
| `[?]`  | Android remove shadows from UI elements -> Material recommends separate by colors, not shadows.                                                                                                                                                                                                                                                                                                                                        |

### Bugs

| Status | Scope      | Bug                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
|--------|------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[x]`  | MyLocation | ![img_3.png](img_3.png) Both platforms, check how the app behaves when increasing font size in route planner. There shouldn't be unreadable texts.                                                                                                                                                                                                                                                                                                                                       |
| `[x]`  | MyLocation | Bug: Android. Configuration changes (rotation, dark mode, language, font scale) lose the live compass (and follow) mode: the activity and the Mapbox map are recreated, `MapViewportState` idles the old map's viewport on dispose and the status observer reads it as a user pan (`FollowingDisabled`). Fix: only `USER_INTERACTION` idles end following, re-apply the follow state instantly on a recreated map (`MapCreated`), the ViewModel stops following on every `UpdateCamera`. |
| `[-]`  | MyLocation | Possible bug: Android. My location marker disappears or show in the wrong layer order. Check if it's possible that layer order messes up in some situations. ![img_2.png](img_2.png)                                                                                                                                                                                                                                                                                                     |
| `[x]`  | MyLocation | Bug: iOS. If I switch to dark mode on iOS and open a light-only raster map, not all markers are shown in light mode ![img.png](img.png)                                                                                                                                                                                                                                                                                                                                                  |
| `[ ]`  | Design     | iOS: Dynamic Type is ignored by most texts. 94 `.font(.system(size: N))` in 47 files are fixed points; replace them with text styles (`.body`, `.subheadline`, `.caption` …) or `@ScaledMetric(relativeTo:)` for in-between sizes, keep map overlays / attributions fixed, cap fixed-height rows with `.dynamicTypeSize(...)`, then add a SwiftLint custom rule banning `.font(.system(size:`                                                                                            |
| `[ ]`  | MyLocation | There is no hard timeout for a location fix. If My Location button is clicked and location fix doesnt come, it loads inifinitely. After a fixed timeout, we should show an alert "Couldn't find location, try again later"                                                                                                                                                                                                                                                               |
| `[ ]`  | Map        | Bug: iOS. With the Standard (City) base layer, closing the Layers sheet flashes the map empty for a few frames right after the dismiss animation, then it redraws. Satellite/Outdoors don't flash.                                                                                                                                                                                                                                                                                       |
| `[ ]`  | GPX        | Bug: Travel time. `naismith()` downhill corrections never apply: `atan(slope)` is in radians but compared to -5 / -12 degrees, so descents are timed like flat ground.                                                                                                                                                                                                                                                                                                                   |
| `[?]`  | Settings   | Bug: (Could repro only once) Android and iOS?. 1. For waypoints the infow window is not shown by default. 2. Roundtrip GPX file shows 0m 0min for the ROUNTRIP POI.                                                                                                                                                                                                                                                                                                                      |

### Design

| Status | Scope          | Bug                                                                                                                                                                                                        |
|--------|----------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | Landscapes&OKT | Slow down the section / landscape animations, moving from section to section happens too quickly                                                                                                           |
| `[ ]`  | Android-Design | Theming, coloring fixes, i like ios colors more ![android_theming_ios_colors_1.png](images/android_theming_ios_colors_1.png). ![android_theming_ios_colors_2.png](images/android_theming_ios_colors_2.png) |
| `[ ]`  | Android-Design | Android: lighter secondary text, like on iOS. Set `onSurfaceVariant` in `Theme.kt` (Material's default today): `#6C6C70` light, `#A3A3AA` dark; iOS's exact grey is under 4.5:1 contrast. Changes every screen with secondary text, plus small icons and toggle labels. Adjust the texts that use it with alpha: SearchBar, HuKiTextFieldDefaults, RecentGpxSection, DestinationInfoWindow. Check the main screens in light + dark. ![android_secondary_text_color.png](images/android_secondary_text_color.png) |

### FEATURE: Map

| Status | Scope | Task                                                                                                                                                               |
|--------|-------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | Map   | For people with poor vision, create a "high-contrast" version, which add more visibility to labels, map elements.                                                  |

### FEATURE: Layers

| Status | Scope  | Task                                                                                                                |
|--------|--------|---------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | Layers | Make the foresty-small roads visible from higher zoom levels - got a complaint that in Mapnik they are more visible |
| `[R]`  | Layers | Remember the selected HU or EU or Cycle overlay in user preferences - save in DataStore                             |

### FEATURE: Offline maps

How it works: [OFFLINE_MAPS.md](../docs/OFFLINE_MAPS.md).

| Status | Scope                | Task                                                                                                                                                                       |
|--------|----------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[x]`  | QA                   | Let's do a last QA session on Android - iOS                                                                                                                                |
| `[x]`  | QA                   | Let's do a claude test downloading the max limit for each layer type separately, to test the providers                                                                     |
| `[x]`  | QA Outcome           | Offline Areas screen - What happens if GPX is renamed? Can we sync with the new name?                                                                                      |
| `[x]`  | QA Outcome           | Make red icon indicating its a destructive actions ![img.png](docs/img.png)                                                                                                |
| `[ ]`  | Offline - App Stores | Add offline screenshots, add store descriptions, add fb post screenshots                                                                                                   |
| `[x]`  | Guides - Offline     | Add an offline guide screen to Menu-Guides explaining cached tiles vs downloaded offline areas, limits                                                                     |
| `[ ]`  | Offline indicator    | Status area at the top-left of the map: one container for the banner or its collapsed icon, banner back at the top ([design](#offline-indicator))                          |
| `[ ]`  | Offline indicator    | Scale bar, altitude and landscape compass follow the status area's animated height; iOS: own SwiftUI scale bar (Mapbox's can't animate)                                    |
| `[ ]`  | Offline indicator    | Shared `MapStatus` model + `MapStatusController` (priority, transient / persistent); the unfinished download banner moves onto it                                          |
| `[ ]`  | Offline indicator    | Offline status: "Nincs internetkapcsolat" banner when the connection drops, collapses to the offline indicator after ~4 s, stays while offline                             |
| `[ ]`  | Offline indicator    | Morph: the banner shrinks around its icon into the indicator, a tap expands it again; reduce motion → fade                                                                 |
| `[ ]`  | Offline indicator    | Back online: short "Újra online" success banner, the indicator goes away                                                                                                   |
| `[?]`  | Refused layers       | A refused layer is not offered again (remote kill switch)                                                                                                                  |
| `[?]`  | Backoff              | Downloader: back off on 503 / 5xx / timeouts, after real usage numbers from Analytics                                                                                      |
| `[?]`  | Background downloads | Android WorkManager (+ `dataSync` service), iOS 26 `BGContinuedProcessingTask`, only if users ask ([runner](#background-downloads))                                        |

#### Before release

- **Tile server operators** (Freemap, OpenTopoMap, turistautak.hu, Waymarked Trails): ask for their bulk download policy,
  and tell them about the separate `HuKi-O` User-Agent.

#### Offline indicator

The offline banner doesn't disappear while the device is offline: it turns into a small round indicator, so the
app's offline mode stays visible the whole time. The same mechanism serves later hiking states (off trail, …).

- **Status area**: one container at the top-left of the map, under the status bar, holds either the expanded banner
  or the collapsed indicator(s). Its current height is the only layout input for the rest of the map's top edge.
- **Morph**: the banner's icon stays in place; title, subtitle and close button fade out and the card shrinks around
  the icon (width and corner radius animate) into a round glass button. A tap on it expands the banner again.
  Android: one composable animating its width and shape; iOS: one view animating its frame and corner radius
  (or `matchedGeometryEffect`). Reduce motion: a cross-fade instead.
- **Map ornaments**: the scale bar, the altitude and the landscape compass sit below the status area, offset by its
  animated height (0 → banner ~80 dp → indicator ~44 dp → 0). Android: one animated padding passed to `MapContent`.
  iOS: Mapbox's scale bar only moves through `OrnamentOptions` margins, which jump, so it's replaced by our own
  SwiftUI scale bar (metres per point from zoom and latitude) that animates with the altitude. The Mapbox logo and
  attribution stay top-right: the indicator never reaches them, the banner covers them only for a few seconds.
- **Model** (commonMain): `MapStatus(id, type: StatusBannerType, icon, title, subtitle, mode, priority)`,
  `mode` = TRANSIENT (hides itself, e.g. unfinished download) or PERSISTENT (collapses to the indicator, e.g.
  offline). `MapStatusController` keeps the active statuses: one expanded banner at a time by priority, persistent
  ones stacked as indicators. `MainUiState` gets one `mapStatus` field instead of one per feature.
- **Offline**: WARNING type, a crossed-out cloud icon. Expanded when the connection drops, collapsed after ~4 s,
  removed when back online, followed by a short SUCCESS "Újra online" banner.
- Accessibility: the indicator is a button labelled e.g. "Offline, tap for details"; the banner is announced when it
  expands. Respects the side panel inset and landscape like the banner layer does.

The offline banner's design ("Nincs internetkapcsolat" / "A letöltött területeken a térkép offline is működik"):

![Status banners](images/offline_status_banners.png)

#### Background downloads

Only if users ask. Today's downloads run in the foreground only.

- Android, cheapest: WorkManager without a foreground service. It runs ~10 min at a time and finishes eventually, with no
  notification and no new permission.
- Android, reliable: WorkManager with a `dataSync` foreground service. Needs a Play Console declaration, the notification
  permission (13+) and fits a 6 h / 24 h budget (15+).
- iOS 26+: `BGContinuedProcessingTask`, started from the user's tap. iOS 18–25 has no equivalent.
- Not `DownloadManager` (one notification per file) and not background `URLSession` (thousands of tiny tasks are
  throttled).

#### Backoff on busy servers

Decide from real numbers. Needs a `server_busy` metric first (5xx and timeouts, a counter in `RasterDownloadProgress`).

- Needed at all: the share of a server's downloads with `server_busy` > 0, and of those with `failed_tiles` > 0. In the
  OKT-01 test OpenTopo answered 51 times busy, and no tile failed.
- Many users at once: `tiles` summed per server per hour.

### FEATURE: Landscape orientation

| Status | Feature                                                                                                                        |
|--------|--------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | iOS-Landscape: Mapbox scale bar should be less wide (Android works fine, Mapbox had a built-in option)                         |
| `[ ]`  | Landscapes/Categories sheet: proper landscape support on both platforms (rotation while open, detents/heights, camera padding) |
| `[?]`  | iOS-Landscape: Move the sheet to left to match Apple Maps behavior, so Map is more visible in the right side                   |

### FEATURE: My Location

| Status | Scope      | Task                                                                                                                                                                                                                                                                  |
|--------|------------|-----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | MyLocation | Location permission rationale screen: show a "why we need location" priming screen before the OS prompt (and a denied → open-Settings recovery path). Location permission has a 33% blind spot. 213 granted, 10 denied_always, and 110 users (33%) never fire either. |

### FEATURE: Search

| Status | Scope  | Task                                                                                                                                                                                                                                                                            |
|--------|--------|---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | Search | No mic/voice icon. Search by voice Consider adding one between the text and hamburger.                                                                                                                                                                                          |
| `[ ]`  | Search | In-memory LRU cache keyed by Request                                                                                                                                                                                                                                            |

### FEATURE: Destinations

| Status | Scope        | Task                                                                                                                                  |
|--------|--------------|---------------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | Destinations | Add VIA FERRATA as challenge                                                                                                          |
| `[ ]`  | Destinations | Kisvasutak: Show waypoints. GPX generation is ready: `generate-scenic-railway-gpx` skill (`tools/python/generate_scenic_railways.py`) |

### FEATURE: Versioning + WhatsNew

| Status | Scope    | Task                                                                                                                                                                                               |
|--------|----------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | WhatsNew | Add "Follow on Facebook" section to WhatsNew's bottom.                                                                                                                                             |
| `[ ]`  | WhatsNew | Version history screen under Settings: list every release + date + notes (uses the full `releases` list).                                                                                          |

### FEATURE: GPX

| Status | Scope | Task                                                                                                                       |
|--------|-------|----------------------------------------------------------------------------------------------------------------------------|
| `[?]`  | GPX   | Also: Auto-detect direction next to manual setup                                                                           |

### FEATURE: GPX Collection

| Status | Scope         | Task                                                                                                                                                                                                                                                                                                                                                                           |
|--------|---------------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[x]`  | GPXCollection | Reduce the landsacpes text size, like "Börzsöny, Dunakanyar" -> "Börzsöny" ![gpx_collection_landscape_text.png](images/gpx_collection_landscape_text.png). Lets remove the planner/imported tags and add a leading icon to the title/subtitle rows. Below the icon write "Tervező/Import", sg like this ![img_4.png](img_4.png).                                               |
| `[x]`  | GPXCollection | Implement rename GPX file. Copy the sheet styling from Route Planner Comments ![img_5.png](img_5.png)                                                                                                                                                                                                                                                                          |
| `[ ]`  | GPXCollection | Searchbar, free search text by gpx name                                                                                                                                                                                                                                                                                                                                        |
| `[ ]`  | GPXCollection | "Mark Completed" GPX files. Updated metadata schema.                                                                                                                                                                                                                                                                                                                           |
| `[ ]`  | GPXCollection | Bulk import multiple GPX files: "Import" button in the top bar + empty state, multi-select picker (Android `OpenMultipleDocuments`, iOS `.fileImporter(allowsMultipleSelection: true)`), shared `FilesImported(uris)` event looping `readGpxFile`, keep going on failures, "Imported X of Y" result, count-only analytics. Later: `ACTION_SEND_MULTIPLE` / iOS document types. |

### FEATURE: Place Details

| Status | Scope        | Task                                                                                                                                            |
|--------|--------------|-------------------------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | PlaceDetails | iOS: open shared locations via a Share Extension (Google Maps / Apple Maps links), iOS Photos always opens Apple Maps                           |
| `[ ]`  | Landscapes   | `huki.hu/landscape?id=` (and legacy `osmId=`) App Link opens the landscape, as in HuKi-Android                                                  |
| `[ ]`  | PlaceDetails | Allow dragging the marker to refine the pick (re-geocode on drop)                                                                               |
| `[x]`  | PlaceDetails | Tap a base map POI (`poi-label`: name, category, maki icon) to open Place Details from the tile data (free, offline); load extra details online |

### FEATURE: PlaceHistory

| Status | Scope        | Task                                                                                |
|--------|--------------|-------------------------------------------------------------------------------------|
| `[ ]`  | PlaceHistory | Add the PlaceSource indicator (long-tap, destinations etc.) to place history screen |

### FEATURE: Route Planner

| Status | Scope                | Task                                                                                                                                                                                                                                                                                         |
|--------|----------------------|----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | RoutePlanner         | For both route planner and round trip wizard. In minimized state add an "eye" fab above-right the sheet, which does the same as GPX eye icon, temporarily hides the route so we can see behind the route and check hiking routes while planning.                                             |
| `[ ]`  | RoutePlanner         | Landscape mode: the expanded sheet is taller than the screen, its header slides under the status bar, the stats squash and Save Route is cut off, no map is left visible. Needs a landscape layout (e.g. side panel) on both platforms → side panel                                          |
| `[ ]`  | RoutePlanner         | Add guard if "Route Plan" next destination is too far away >50km -> Show a warning message, the stop is too far away                                                                                                                                                                         |
| `[ ]`  | RoutePlanner         | In-memory LRU cache keyed by RoutePlanRequest (profile + waypoints),                                                                                                                                                                                                                         |
| `[?]`  | RoutePlanner         | When the roundtrip brings back you in the same route, lets mark the "turning back" point somehow                                                                                                                                                                                             |
| `[?]`  | RoutePlanner         | Android: a long/fast swipe down on the planner sheet targets Hidden, which the dismiss guard rejects, so it snaps back to expanded instead of minimizing. A moderate drag minimizes correctly.                                                                                               |
| `[?]`  | RoutePlanner         | Add support for converting to round trip through MAP. If users click on the START WP, there should be a toolbar "Finish with round trip" button, which adds the first wp as the last one.                                                                                                    |
| `[?]`  | RoutePlanner         | Pre-warm: call `/health` once remaining drops below the reserve, to hide the ~6 s cold start                                                                                                                                                                                                 |
| `[?]`  | RoutePlanner         | Remote Config (`routing_mode`, `gh_credit_reserve`) — needs Firebase Remote Config on both Android and iOS first; defaults in code                                                                                                                                                           |


### FEATURE: Discover

| Status | Scope    | Task |
|--------|----------|------|
| `[ ]`  | Discover |      |

### FEATURE: OKT

| Status | Scope | Task |
|--------|-------|------|
| `[ ]`  | OKT   |      |

### FEATURE: Menu & Settings

| Status | Scope  | Task                                                                                |
|--------|--------|-------------------------------------------------------------------------------------|
| `[ ]`  | Guides | Add "Problem on route" to Guides section.                                           |
| `[ ]`  | Guides | Add a section for "Slope coloring" and "Travel Time calculation" to Guides section. |

#### Guides: Report problem on route

- Use MTSZ (Magyar Természetjáró Szövetség) email's to report a problem
- Include location (latitude, longitude)
- Possible link to openstreetmap.org which include the problematic point

### FEATURE: Support + Billing

| Status | Scope   | Task                                                                                                                                                                                                                                                                                                                                       |
|--------|---------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | Support | If the user is supporter, implement an easter egg. At random times (make it rare), show the chosen animal as a POI in the map. It should have a reveal animation, with a drop shadow. Sg like: ![support_easter_egg_animal.png](images/support_easter_egg_animal.png). On click it shows a thanks info window and dismisses shortly after. |

### FEATURE: Analytics

| Status | Scope     | Task                                                                                                                |
|--------|-----------|---------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | Analytics | My Location: No-signal / GPS lost                                                                                   |
| `[ ]`  | Analytics | Search with no results                                                                                              |
| `[ ]`  | Analytics | GPX as params: attach distance_km and waypoint_count as params                                                      |
| `[ ]`  | Analytics | whats_new_shown, whats_new_dismissed                                                                                |
| `[ ]`  | Analytics | Offline - somehow monitor if user goes offline -> really helpful measurement, how many ppl experiencing it on hikes |

Lets plan the support strategy for Android (google-play-billing) - iOS().

## Ideas / Experimental features

### AIRoutePlanner

Users describe what they want in the hike, and ChatBot can process the stops and creates a route plan

![ai_route_planner_chatgpt.png](images/ai_route_planner_chatgpt.png)

In this example, HuKI can process the stops suggested by ChatGPT and creates a route plan.

Decision: manual prompt + readable `huki.hu/route` link first (Phase 1A PoC → 1B), native AI integrations (AppFunctions, App Intents, MCP) postponed.

| Status | Phase | Task                                                                                                        |
|--------|-------|-------------------------------------------------------------------------------------------------------------|
| `[ ]`  | 1B    | Better example text                                                                                         |
| `[ ]`  | 1B    | iOS: read the clipboard once the scene is `.active`, cold start link wins over session restore / What's New |
| `[ ]`  | 1B    | Validation (near Hungary, swapped lat/lon), web page at `huki.hu/route-planner/import`                      |
| `[ ]`  | 1B    | Analytics, Crashlytics, Maestro E2E, state restoration of an imported plan                                  |
| `[ ]`  | 2     | AI Route Planner screen: request field + ChatGPT / Gemini buttons, "Copy prompt for another AI"             |
| `[ ]`  | 2     | Idea chips: food on the way, timetables, Kéktúra stamps, railways / boats, seasons (prompt lines only)      |
| `[ ]`  | 2+    | Stroller / easy / dog routing profile (custom model + `p=` link parameter), stop notes (`d=`)               |

[AI_ROUTE_PLANNER.md](docs/AI_ROUTE_PLANNER.md)

### Hosting our own tile server for hiking layer

- Actual tile server is "https://a.tile.openstreetmap.hu/tt/{z}/{x}/{y}.png"
- The main idea is to host our own tile server for hiking layer and switch from actual
- Mapbox Tile Server format, MTS
- Hiking layer can be downloaded from: https://data2.openstreetmap.hu/index.php
- TuraReteg.sqlitedb, ttszin.zip, tt.zip etc. ![hiking_layer_downloads.png](images/hiking_layer_downloads.png)
- Create a vector tile server based on the tile PNGs
- Set periodic sync for the tiles e.g. 2 weeks

[VECTOR_HIKING_LAYER.md](docs/VECTOR_HIKING_LAYER.md)

| Status | Scope  | Task                                                                                                                                                                                 |
|--------|--------|--------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `[x]`  | Layers | Wire HuKi-Tiles to both platforms                                                                                                                                                    |
| `[x]`  | Layers | Remove tt leftovers                                                                                                                                                                  |
| `[x]`  | Layers | User settings for hiking layer in Layer Settings sheet, saved in DataStore ![img_6.png](img_6.png)                                                                                   |
| `[x]`  | Guides | Add a new section to SymbolGuide screen: "További turistajelzések". Add new symbol explanations for the new ones.                                                                    |
| `[x]`  | Layers | Tappable trails. [VECTOR_HIKING_LAYER.md](docs/VECTOR_HIKING_LAYER.md). ! A new sheet which lists all routes which are on the tapped route.                                          |
| `[x]`  | Layers | On trail list Symbol icon click, a symbol explanation tooltip is showed (Tooltip UI example is in Discover-Info tooltip). Extract to a reusable component if makes sense.            |
| `[x]`  | Layers | Publish prod version of HuKi-Tiles                                                                                                                                                   |
| `[?]`  | Layers | Add an option to hiking layer settings so "On tap show the route details"                                                                                                            |
| `[?]`  | Layers | Tappable trail sheet: "Open as GPX" per route, into GPX Details. HuKi-Tiles builds one GPX per route (chained ways + DEM elevation), hosted statically by relation id (hosting TBD). |

### FEATURE: Favorite POIs

- Mark POIs as favorites (long-tap on map, destinations etc., any POI).
- Favourites record the geocoded name and optional comment
- Make grouping possible, e.g. "Kedvenc túráim", "Gomba gyűjtő helyek".
- Add export to GPX option.

### FEATURE: Route recording and saving it as GPX file

#### FEATURE: Haptic warning for going off the GPX route

No "Always" / `ACCESS_BACKGROUND_LOCATION` needed: the user starts the session in the foreground, "While Using" carries over.

- Detection (`commonMain`): distance to nearest point on the GPX track, hysteresis (off route > 50 m, back on track < 30 m),
  skip checks on poor accuracy, match the nearby track part only (loops, out-and-back tracks). Alert only on state change.
- iOS: `UIBackgroundModes` → `location`, `allowsBackgroundLocationUpdates = true`, `CLBackgroundActivitySession` (iOS 17+).
  Blue status bar indicator; App Review needs a background mode justification.
- iOS haptics: `UIFeedbackGenerator` is foreground only → use a local notification (notification permission, system
  vibration) or a Live Activity alert (`alertConfiguration`). No custom haptic patterns while locked.
- Android: foreground service, type `location`, started from the foreground. `FOREGROUND_SERVICE` +
  `FOREGROUND_SERVICE_LOCATION` + `VIBRATE` (install-time), `POST_NOTIFICATIONS` (Android 13+ runtime, service runs even if
  denied). Any vibration pattern possible. Play Console foreground service type declaration (video).
- Battery: `distanceFilter` ~10–20 m, skip the check when not moving.

### FEATURE: Webcams

### FEATURE: Route Planner: Wandering mode

Goal: Set a single starting point (e.g. parking), and show the straight line distance from the point. Works like a GPX
with waypoints only, set a few points and leave the user to decide which route to follow.

### FEATURE: GPX Info Panel (remaining time, distance, elevation gain/loss)

| Status | Scope    | Task                                           |
|--------|----------|------------------------------------------------|
| `[ ]`  | GpxPanel | Use GPX panel on Start / GPX Details -> hidden |
| `[ ]`  | GpxPanel | Elapsed time                                   |
| `[ ]`  | GpxPanel | Distance from Start                            |
| `[ ]`  | GpxPanel | Distance from End                              |
| `[ ]`  | GpxPanel | AVG Speed                                      |
| `[ ]`  | GpxPanel | Expected arrival based on dist/AVG speed       |

### FEATURE: iOS Live Activity (lock screen + Dynamic Island)

iOS counterpart of Android's show-when-locked: iOS can't show the app over the lock screen, so a Live Activity (ActivityKit)
shows live hike info there instead, like Apple Maps navigation. Depends on Background location monitoring and the GPX Info Panel.

| Status | Scope        | Task                                                                                                                          |
|--------|--------------|-------------------------------------------------------------------------------------------------------------------------------|
| `[ ]`  | LiveActivity | Widget extension target + `NSSupportsLiveActivities`, user can disable it in iOS Settings                                     |
| `[ ]`  | LiveActivity | Start on opened GPX / my location follow, on clear / stop                                                                     |
| `[ ]`  | LiveActivity | Content: distance left, elapsed time, altitude, next waypoint (no live Mapbox map, `ContentState` ~4 KB, static snapshot max) |
| `[ ]`  | LiveActivity | Updates while locked need background location mode ('While Using' is enough, no "Always") + App Review justification          |
| `[ ]`  | LiveActivity | Privacy: shown to anyone on the lock screen, no GPX names / precise places unless the user opts in                            |
| `[ ]`  | LiveActivity | 8 h active limit (+4 h on lock screen), handle expiry for long hikes                                                          |

### FEATURE: Camera panel

Inspired by the debug camera panel (DEBUG_CAMERA_PANEL_ENABLED), add this as a usable feature for users. This might be useful, they can record their
exact location / zoom level with a CROSS marker.

### FEATURE: GPX Collection Import/Export (device-to-device, no cloud)

Goal: share/back up the whole GPX collection between devices without cloud or auth. Principle: separate **format** (a
portable collection file) from **transport** — let the OS own transport (AirDrop, Quick Share, Bluetooth, Files/USB,
email, chat). A zipped bundle is plain data, so an Android export imports on iOS and vice-versa.

| Status | Scope      | Task                                                                                                    |
|--------|------------|---------------------------------------------------------------------------------------------------------|
| `[ ]`  | GPX Export | `GpxCollectionArchiver` (expect/actual): zip `gpx/external` + generated `manifest.json`                 |
| `[ ]`  | GPX Export | Export action → native share sheet (iOS ShareLink / Android ACTION_SEND + FileProvider)                 |
| `[ ]`  | GPX Import | `GpxCollectionArchiver` unzip to temp, then loop each `.gpx` through `GpxStorage.saveToFileSystem`      |
| `[ ]`  | GPX Import | iOS: declare imported/exported UTI + `CFBundleDocumentTypes`, handle inbound via `.onOpenURL`           |
| `[ ]`  | GPX Import | Android: `<intent-filter>` ACTION_VIEW/ACTION_SEND for `.hukigpx`/zip, read URI in `onNewIntent`        |
| `[ ]`  | GPX Import | Extend existing file pickers to also accept `.hukigpx`/`.zip`                                           |
| `[ ]`  | GPX Import | Manifest-driven import preview/summary ("X new, Y duplicates")                                          |
| `[ ]`  | GPX Import | iOS unzip needs a lib (ZIPFoundation via SPM or libarchive); Android uses `java.util.zip`               |

### FEATURE: Hike Finder

Goal: Create a search engine for hiking routes which have downloadable GPX files. The crawler parses the most important
HU hiking sites:

- aktivkalandor
- kirandulastippek
- mozgasvilag
- termeszetjaro

Input: the user can search a route by

- location / area
- distance (e.g. routes around 10km)
- difficulty Output: a list with links pointing to the route article inside the website.

Example:
Input: Dobogókő area, 10km, medium difficulty Output:

- https://kirandulastippek.hu/budapest-kornyeke/dobogoko
- https://www.mozgasvilag.hu/turazas/turautak/szep-kilatasos-pilisi-cukitura-dobogokore-es-vissza
- https://www.termeszetjaro.hu/hu/tour/gyalogtura/dobogoko-ket-arca-az-eszaki-vadregenybol-a-deli-napos-oldalra/36765072/

Keep in mind:

- Comply with website terms and conditions
- All websites should be asked to participate / allow after POC is done
- Do not store the GPX files, or any legal/proprietary data
- App just redirects the user to the link in a browser


- Create a crawler for hiking collection websites (Term, AktivM etc.).
- Create a DB based on the crawled info.
- Build a search engine on top of it.

### FEATURE: HuKi Guesser

GeoGusesser game for HuKi.

---

## Completed

| Feature        | Notes                                                        |
|----------------|--------------------------------------------------------------|
| Map            | Mapbox                                                       |
| My location    | Mapbox + Google Fused Location Provider                      |
| Layers         | Mapbox Outdoor, Street, Satellite, Hiking                    |
| Search         | Place Autocomplete, Destinations, Recent GPXs, Recent Places |
| Menu           | Features, Contact, Supporters                                |
| GPX            | GPX Import, Layers                                           |
| GPX Details    | GPX Details Sheet with basic info, Maps Navigation           |
| GPX Menu       | GPX Visibility, Overview, Clear, Distances                   |
| GPX Collection | GPX File list view, GPX Tutorial screen                      |
| GPX Metadata   | Store GPX Metadata in a JSON                                 |
| Place History  | Place History list view                                      |
| Destinations   | Destinations with Popular, Ladnscapes, Nearby                |
| WhatsNew       | Versioning, WhatsNew Sheet                                   |
| Guides         | GPX Guide, Trail Symbols Guide                               |
