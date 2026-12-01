# Project Context: Kotlin Multiplatform (KMP)

## Build Commands

### Android
```bash
./gradlew :composeApp:assembleDebug           # Build debug APK
./gradlew :shared:testAndroidHostTest         # Run shared unit tests
./gradlew :composeApp:testDebugUnitTest       # Run app unit tests
./gradlew ktlintCheck                         # Run KtLint on every module, like CI
./gradlew detekt                              # Run Detekt on every module, like CI
./gradlew lint                                # Run Android Lint on every module, like CI
./gradlew :composeApp:connectedAndroidTest    # Run instrumented tests (requires emulator/device)
```
- Android Studio: **"All Instrumented Tests"** run config (`.idea/runConfigurations/All_Instrumented_Tests.xml`) runs every instrumented test in `composeApp` on a connected device/emulator with the native test UI.

### iOS
Build on Booted device:
```bash
./xcodebuild \
  -project iosApp/iosApp.xcodeproj \
  -scheme iosApp \
  -configuration Debug \
  -destination "platform=iOS Simulator,id=$(xcrun simctl list devices | grep Booted | awk -F '[()]' '{print $2}')"
```
Lint:
```bash
(cd iosApp && swiftlint --strict)
```

### Shared
- Build: `./gradlew :shared:compileKotlinIosArm64`
- Tests (JVM / Android actuals): `./gradlew :shared:testAndroidHostTest`
- Tests (Kotlin/Native / iOS actuals): `./gradlew :shared:iosSimulatorArm64Test`
- Both at once (macOS only): `./gradlew :shared:allTests`

## Project Overview
- **Domain**: Hiking application for Hungarian landscapes, trails, destinations.
- **Type**: Kotlin Multiplatform (KMP).
- **Target Platforms**: Android, iOS.
- **KMP approach**: "Do not share UI", so iOS UI is written in SwiftUI.
- **UI Frameworks**: Jetpack Compose for Android, SwiftUI for iOS.
- **Target Platform APIs**:
  - Android: minSdk=26, targetSdk=37, compileSdk=37
  - iOS: Xcode=27+ (iOS 27 SDK, required by App Store Connect from 2027-04), Deployment Target=18.2
- **Package IDs**:
  - Android: `hu.mostoha.mobile.android.huki` — debug builds append ".debug"`
  - iOS: `hu.mostoha.mobile.ios.huki`
- **Project Structure**:
  - `:composeApp`: Android native code. A plain `com.android.application` module on AGP 9 built-in
    Kotlin (`src/main`, `src/test`, `src/androidTest`) — not a KMP module.
  - `:iosApp`: iOS native code.
  - `:shared`: Shared kotlin code.
    - `:shared:commonMain`: Common code.
    - `:shared:androidMain`: Android specific shared code. Built by the
      `com.android.kotlin.multiplatform.library` plugin, which is variant-agnostic: no build types,
      and no generated `BuildConfig` (see `BuildFlags.android.kt`).
    - `:shared:iosMain`: iOS specific shared code.
- **Supported app languages**: English, Hungarian.
- **Supported device orientations**: Portrait and Landscape.

## Chores

Chores is a checklist which should be checked for every "feature complete" code review.

- Unit tests
- Instrumentation tests (e.g. Repository tests)
- UI tests (Maestro E2E) locally, the whole suite run on both platforms (CI only runs smoke suite)
- Smoke UI tests - are they affected by the change?
- Screenshots: for a feature implementation, capture the key steps mid-flow on both platforms (Maestro `takeScreenshot`), then open them in Preview (`open -a Preview <files>`) for review
- Lint passes — ktlint, Detekt, SwiftLint
- Compose Previews
- Potential re-usable Compose / SwiftUI UI components
- Independent UI styling - Material Design / SwiftUI guidelines followed
- Use official Material Design / SwiftUI components where possible, avoid custom UI solutions
- Dark mode (Colors)
- Does the change affect Landscape, Tablet or Foldable views?
- Translations
- Accessibility labels (e.g. strings.a11y_close)
- TestTag IDs for Maestro element targets
- Analytics: check for worth-to-measure events
- Crashlytics: check for worth-to-measure non-fatals, logs, breadcrumbs 
- Ask: should the state be restored for this feature? Handle process death if so
- Ask: what happens with this feature in offline mode? → for a hiking app offline mode is crucial
- Permissions denied / not-granted paths
- Docs updated — AGENTS.md / README.md
- Privacy Policy: check if change is necessary

## Technology Stack
- **MapBox**: Used for the map engine.
  - Mapbox version for Android and iOS: `11.35.6`
  - **On every Mapbox update**: run the offline QA's "After a Mapbox upgrade" list (`tools/docs/OFFLINE_MAPS.md`)
    on both platforms. The storage card reads Mapbox's internal tile store database (`DefaultMapboxTileStoreUsageReader`),
    whose schema can change with any release: the offline cache audit fails when it does.
  - Always make sure the Mapbox API / SDK functions exist and available
  - Android: MapBox is used with Jetpack Compose
  - Android API reference: https://docs.mapbox.com/android/maps/api/latest/
  - iOS: MapBox is used with SwiftUI
  - iOS API reference: https://docs.mapbox.com/ios/maps/api/latest/documentation/mapboxmaps/
  - **Base layers**: `OUTDOORS` (classic style), `CITY` (shown as Standard) and `SATELLITE` (Standard Satellite), `TUHU` (turistautak.hu), `MAPNIK` (`tile.openstreetmap.org`) and `OPEN_TOPO` (`tile.opentopomap.org`, zoom ≤17): raster tiles on an empty style, `RasterBaseMap`.
    - Raster base maps: light only. Layer settings panel (`Sheet.MapLabelScale`, `MapScaleUiEvents`, opened from Settings → Layer settings and the Layers sheet gear): a label scale slider plus `MapTileScale` NORMAL / LARGE for every raster base map and overlay; LARGE loads one zoom level lower at 2x (raster tiles only scale in powers of two). Without a saved tile scale, a custom label scale ≥150% starts on LARGE; the first label scale change saves it. Selecting TuHu hides the hiking overlay, leaving it shows the overlay again.
  - **Overlays** (`OverlayLayer`, drawn in `MapUiState.visibleOverlays` order): hiking trails (on by default, vector: the HuKi-Tiles Mapbox tileset `HikingVectorStyle.TILESET_URL`, drawn by `HikingVectorLayer` / `HikingVectorMapContent` in the tt look, jel sign stacks drawn on demand from `JelSymbol` icons; MTB routes can be hidden in its settings, by filters only), Freemap trails (`outdoor.tiles.freemap.sk/o/hiking/…@2x`, sharp 512 px tiles at `tileSize` 256, also for `MapTileScale.LARGE`: `@4x` took twice the graphics memory for barely sharper trails; Europe-wide, off by default, zoom 9–18: 19+ needs a Freemap premium token) and bike routes (Waymarked Trails cycling, off by default).
  - **Dark mode** Outdoors → custom, graded with a LUT (tools/python/generate_dark_map_lut.py). Standard and Standard-Satellite have official dark variants.
    - `OutdoorsDarkStyle` recolors the layers the LUT can't (roads, paths, rail, water labels, hillshade) with paints solved to grade into target colours: regenerate them with `--outdoors-paints` whenever the LUT changes.
    - The LUT grades image pixels too: the hiking layer's sign stacks are painted through its inverse (`OutdoorsDarkImageGrading`, `--inverse-lut`, regenerate with the LUT), and pure ink colours pass through ungraded.
  - **Tile cache**: Mapbox's default disk cache (1 GB). `TileHttpInterceptor` (Android + iOS) adds a 14-day `Cache-Control` to the Freemap overlay tiles, whose servers send none or `no-cache`. Details: `tools/docs/MAP_TILE_CACHE.md`.
  - **Offline maps**: GPX corridor and hand-drawn area downloads (Mapbox `TileStore` + own raster tile store). Decisions, limits, measured sizes, analytics, the debug tile probe, tile serving and its workarounds, manual QA scenarios: `tools/docs/OFFLINE_MAPS.md`.
    - The hiking layer downloads from Mapbox like a style: `HikingOfflineStyle`, answered by `TileHttpInterceptor`, in its own tile region (`OfflineLayer.MapboxTileset.regionId`). Its packs count towards the 750.
    - Size limits (drawn area km², raster tiles per layer): one place, `OfflineLimits` (commonMain).
    - Foreground only: `AppForegroundMonitor` pauses downloads once the app leaves the foreground (iOS after its
      background time), they continue on return. Downloads a killed app left unfinished are never resumed by
      themselves: a banner on launch offers them once per area (`UnfinishedOfflineDownloads`). Its tap starts
      nothing: it opens the area's download sheet paused, or Offline areas for several areas or when the map shows a
      feature.
  - **Tile User-Agent**: `TileHttpInterceptor` sends `HuKi/<version> (<platform>; +https://huki.hu)` (`TileUserAgentPolicy`) to every overlay and raster base map tile server; offline area downloads send `HuKi-O/<version> (…)` instead. Mapbox's own requests are untouched. Android Mapbox HTTP goes through Cronet, invisible to Android Studio's Network Inspector.
  - **POI taps**: the base map's own labels (Outdoors `MapConstants.OUTDOORS_POI_LAYER_IDS`, Standard / Satellite `poi` featureset) open Place Details straight from the tile data (`MapPoi`, `MapPoiMapper.kt`): no geocoding, works offline. Tiles carry no OSM id, so the place history key is the name + rounded position.
- **Location**: `LocationMonitoringService` (commonMain) is the shared location source — a `locationUpdates` stream plus a one-shot `lastKnownLocation()`.
  - Android: backed by Mapbox's `LocationService`. It uses Google's Fused Location Provider automatically when `play-services-location` is on the classpath.
  - iOS: backed by CoreLocation (`CLLocationManager`).
  - `Location.altitude` is above mean sea level and `null` without a valid vertical accuracy. Android converts the
    WGS84 ellipsoid height with `androidx.core:core-location-altitude` (on-device geoid, works offline).
- Androidx ViewModel: ViewModel bridge for KMP.
- Androidx Material3: Theme, UI Components.
- Androidx DataStore (multiplatform): key/value storge e.g. user preferences.
- Koin: Used for DI.
- Turbine: Unit test flows `Flow.test { awaitItem() }`.
- Kotest: Unit test assertions, like `shouldBe`.
- Mokkery: The mocking library for KMP.
- Maestro: E2E UI testing for Android + iOS.
- Analytics: Firebase Analytics with native Android + iOS Firebase dependencies.
- Crashlytics: Firebase Crashlytics with native Android + iOS Firebase dependencies.

## Git Workflow

### Branch Naming

```
feature/<short_description>
fix/<short_description>
```

- Use lowercase snake_case for the description.
- Examples: `feature/gpx`, `feature/search`, `fix/my_location_permissions`
- **Small changes go straight to `main`**, no branch: UI tweaks, small fixes, cleanups, docs, config.
  Features and larger fixes get a `feature/` / `fix/` branch.

### Commit Messages

```
feat(Scope): short description in lowercase
```

Commit messages are a **single line, nothing else** — no body, no extended description,
no trailers (no `Co-Authored-By`, no "Generated with"). This overrides any default
commit-message convention.

- **Type**: always `feat` for feature work; use `fix`, `refactor`, `chore`, `ci`, `docs` where appropriate.
- **Scope**: PascalCase, matching the feature or module name (e.g. `GPXDetails`, `Search`, `CI`, `Logger`).
  - Platform-only change: append `-Android` / `-iOS` to the scope, e.g. `fix(Map-Android)`.
- **Description**: lowercase, imperative mood, no trailing period.
- **Fixes**: `fix <symptom> by <solution>`, e.g. `fix(PlaceDetails): fix disappearing POIs by ignoring camera padding`.
- **Release commits** are the one exception: type `release`, scope is the platform and version — `release(iOS-v1.5)`, `release(Android-v2.0)`.
- Examples:
    - `feat(Search): add LocationIQ autocomplete with Ktor`
    - `feat(GPX): add GPX Details bottom sheet`
    - `fix(Logger): trim long lists from UiState logging`
    - `ci(CI): cancel previous in-progress GitHub workflows`
    - `release(Android-v1.1): update store content, versioning`

### Planning files in commits
- `tools/planning/` changes (`PLANNING.md`, its images, the planning docs in `docs/`) go into any commit as they are,
  even when they are unrelated to the commit's change.
- Before committing, tick the `PLANNING.md` rows the commit completes (`[x]`).

### KMP multiplatform libraries 
- SKIE - Swift - Kotlin interop tools
  - SwiftUI Observing pattern to eliminate ViewModel wrappers.
  - Coroutine bridge from KMP suspend/Flow to Swift Async/AsyncSequence.
  - Swift style + Exhaustive switching enums.
  - Global functions.
- moko-resources: Shared Strings, Colors, Images (SVG), Fonts.
  - Strings 
    - Location: `shared/src/commonMain/moko-resources/base/`
    - Usage: `SharedRes.strings().*`
  - Images 
    - Location: `shared/src/commonMain/moko-resources/images/`
    - Usage: `SharedRes.images().*`
  - Colors 
    - Location: `shared/src/commonMain/moko-resources/colors/`
    - Usage: `SharedRes.colors().*`
- Kermit: Logging.
  - E.g. `Logger.e(exception) { "Network: Failed serialization." }`
  - E.g. `Logger.d { "Map: Camera moved to $latLng" }`
- filekit: File handling (used for reading/writing GPX files).
- Firebase Analytics: user-event logging, wired natively per platform (no third-party KMP wrappers).
  - Shared framework in `shared/**/analytics/`
  - ViewModels log via an injected `AnalyticsService` from the private handler functions (keep `onEvent` branches one-liners)
  - **Event shape**: flatten low-cardinality enums into the event name (`layer_selected_satellite`) so they filter by event name with no setup; use `params` only for high-cardinality/continuous values (needs a registered Custom Dimension in GA4)
  - **Numbers to sum** (sizes, counts, durations) go in `metrics`: sent as numbers, registered as a Custom Metric in GA4
  - **PII rule**: never put free text (search queries), precise coordinates, or place names from user input or the user's location (search results, reverse geocoding, GPX file/route names)
    - Allowed: names / IDs from HuKi's bundled static data (destinations, landscapes, OKT sections). This is a fixed set that doesn't depend on the user, so it can't reveal where they are
- Firebase Crashlytics: crash + non-fatal reporting, wired natively per platform like Analytics.
- Ktor: Networking, Rest APIs.
- **Routing**: GraphHopper hosted API (`https://graphhopper.com/api/1/route`, `GRAPHHOPPER_API_KEY_ANDROID` / `_IOS` in `secrets.properties`) — used by the Route Planner.
  - **HuKi-Routing** fallback: self-hosted GraphHopper for Hungary only (`HUKI_ROUTING_API_KEY` in `secrets.properties`, sent as the `X-HuKi-Key` header, never as a query param). `FallbackRoutePlannerRepository` is a client-side circuit breaker: GraphHopper first, routes with all waypoints inside `RoutePlanConstants.HUKI_ROUTING_BOUNDING_BOX` move to HuKi-Routing once GraphHopper's daily credits drop below the reserve or hit 429 (`RoutingQuotaStore`, DataStore, until `X-RateLimit-Reset`).
  - **Round-trip Wizard**: a `RoutePlannerMode.ROUND_TRIP_WIZARD` of the planner (Menu → Round-trip Wizard). One start + `algorithm=round_trip` with distance, seed and heading, always `ch.disable` (an algorithm limitation); the request carries only the start, so only it is checked against the HuKi-Routing box. Regenerate draws a new seed + heading (`nextRoundTripOptions`).
  - Debug: `FeatureFlags.DEBUG_ROUTING_MODE` forces `GRAPHHOPPER_ONLY` / `HUKI_ROUTING_ONLY` (keep `AUTO` on commit).
- kotlin-serialization: Serialization. 
- Spatial K
  - `:gpx` GPX parsing 
  - `:turf` Geo utilities: distance, bearing etc.
  - `:units` Unit conversions, e.g. `5.kilometers`.

## Architecture
- UDF (Unidirectional Data Flow), MVI
- ViewModel - Bridge between UI and business logic.
- UiState - Immutable data class describing the UI state for a screen at a point in time.
- UiEvents - Intents / Actions / Inputs that trigger UI state changes.
- UiEffects - One-shot events (Toasts, Navigation).

```
UI → UiEvent → ViewModel → UiState
                  ↓
               UiEffect
```

### Architecture rules
- One ViewModel per screen.
- UiState = StateFlow
- UiEffect = Channel → Flow

### Navigation
- **Native per platform, shared ViewModel/state.** Each platform owns its own back stack using its native API.
  - Android: Jetpack `androidx.navigation.compose` — single `NavHost` hosted by `RootNavHost`.
  - iOS: SwiftUI `NavigationStack` with a `@State NavigationPath`, declared in `MainView`.

### Incoming links
- Android `IncomingLinkActivity` (invisible, owns every VIEW / SEND intent filter) forwards what `toIncomingLink()` accepts, with only the caller's URI grants, to `MainActivity` (`singleTask`) with `FLAG_ACTIVITY_NEW_TASK`, so HuKi opens in its own task, never inside the caller's.
- `MainActivity` turns `geo:` VIEW, shared `text/plain`, `https://huki.hu/place` and `/route` App Links and GPX files into an `IncomingLink` and pushes it to `IncomingLinkStore`.
- `MainViewModel` consumes it: `LocationLinkParser` reads `geo:`, Google Maps and HuKi links, `DefaultLocationLinkResolver` follows `maps.app.goo.gl` redirects and searches name-only links with LocationIQ, then Place Details opens. `RootNavHost` pops back to the map.
- GPX files opened from other apps: Android `VIEW` intents (`content:` URIs with GPX mime types, `application/octet-stream` or a `.gpx` path) → `IncomingLink.GpxFile`; iOS `CFBundleDocumentTypes` + `onOpenURL`. Both import with `GpxSource.FILES`.
- **Route links** (AI Route Planner, `tools/planning/AI_ROUTE_PLANNER.md`): `https://huki.hu/route?v=1&name=…&s=Name@lat,lon&…&loop=1`. `RouteLinkParser` reads them also from shared text and copied text with zero-width characters, a link ends at the first whitespace; `RouteLinkMapper` snaps a stop to a same-named bundled destination within 3 km of its coordinates, else keeps the coordinates; a stop without coordinates stays empty. `MainViewModel` opens the Route Planner with them; a planner opened over an open one gets a fresh ViewModel (`MainScreen` keys its `ViewModelStoreOwner` on the seed).
- **Route planner import**: the fixed `https://huki.hu/route-planner/import` link (AI assistants that rewrite the links they build, e.g. Gemini): the route link is on the clipboard. Android reads it once `MainActivity` has window focus → `IncomingLink.RoutePlannerImport` (`Pending` at launch, then `Clipboard`); no route link → alert.
- **Back from an AI assistant**: tapping ChatGPT / Gemini / Copy prompt arms `IncomingLinkStore.markAiRouteHandoff()` for 1 hour (in memory). The first return with a clip set since HuKi last looked clears it and reads that clip (the import link clears it too) (Android: `AiRouteClipboardReturnEffect` on window focus, iOS: `AiRouteClipboard` on `scenePhase` `.active`, after a silent `detectPatterns` check) → `IncomingLink.ClipboardOnReturn`; a route link opens the planner, anything else (or the prompt itself) stays silent.
- A launch link wins over session restore, What's New and the my location fly-in.
- E2E: `maestro_location_link.yaml` (Android only). Route links: no E2E yet (Phase 1B).

### State restoration
- Restore after the OS kills the app in the background. Android: a user swipe-away starts fresh; iOS keeps the session after a swipe-away too, so it restores.
- `MainViewModel` owns the session: restores it in `init`, builds it in `sessionSnapshot()`.
- `MainSession`: what is restored — camera, my-location mode, one GPX / OKT / Landscapes / Route Planner feature (references and flags, never geometry).
- `MainSessionSnapshot`: its `@Serializable` JSON form, mapped in `SessionMapper.kt`.
- `SessionSavedState.kt`: stores the JSON in Android's `SavedStateHandle`; iOS `MainSceneView` keeps it in `@AppStorage` (UserDefaults), written on every `sessionSnapshots` change because `@SceneStorage` only persists on backgrounding.
- E2E: `maestro_state_restoration.yaml`.

## Coding Rules & Constraints

### General
- Don't fight the framework → use the native side best practices, avoid platform anti-patterns
- Common First: Business logic must reside in `commonMain` whenever possible.
- Prefer official + community KMP libraries for wrapping platform-specific code
- Dark mode: Mapbox doesn't have dark modes for its layers (Outdoors, Satellite etc.) so we use light mode only for the map (markers, routes etc.)

### Comments
- Write one only if it says what the code can't (why, invariant, constraint, workaround) and stays true when surrounding code changes.
- Banned: restating the declaration, naming usage sites, cross-platform referrals, comparing to alternatives, doc comments on Composables / SwiftUI views (add a Preview instead).
- Length: none or 1 line preferred; 2–3 lines max, justified in the task summary.
- Kotlin: KDoc `/** */` on declarations, always multi-line (`/**`, ` * text`, ` */`); `//` only inside function bodies.
- Swift: `///` on non-private declarations, `//` on private ones and inside function bodies.

### KMP
- No Java in Common: Strictly avoid `java.*` imports in `commonMain`.
- Prefer interface-based injection via Koin DI for platform-specific code.
- Expect/Actual: Use `expect`/`actual` if you want to call the function from anywhere in your code, without having to inject an instance e.g. `log("message")`, `strings("id")`.
- Use `kotlinx-datetime` for time.
- Use `kotlin.time.Duration` for duration.
- Resources: Use the `shared/src/commonMain/moko-resources` (Moko-resources) for shared strings, colors, fonts.
- SharedDimens: dimension values which shared as a 1-1 mapping with Android DP vs iOS Point
- ViewModels
  - fun onEvent(event: [X]UiEvents) should contain 1 liner actions. Extract to a dedicated function if more complex than 1 line.

### Mappers
- Top-level extension functions `to<Target>()`, grouped per concept in `model/mapper/<Concept>Mapper.kt` (e.g. `GpxMapper.kt`).
- Never in the model classes: `model/data` and `model/domain` must not import each other.
- Never inside repositories / ViewModels, so they stay reusable and unit-testable.
- Injectable Mapper class (Koin) only when the mapping needs a dependency (formatter, locale, clock, resources).

### Unit tests
- Use `Given X - When Y - Then Z`
- Use test functions like:
```
val [input] = X

val [actual] = operation(X)

[actual] shouldBe [expected]
```
- Use Kotest assertions
- Use Turbine for `Flow` testing
- For pure input → output mappings with many cases (parsers, enum, error mappers, etc.), use parametrized tests, pattern: a single `@Test` that iterates a `testCases()` list of `TestCase(input, result)` from the companion object. See `NetworkErrorMapperTest` as reference.
- Use Fakes, avoid NoOp naming

### E2E UI testing
- Test cases are written in Maestro `yaml` files under `./maestro/*.yaml`
- Global, reusable flows are under under `./maestro/subflows/*.yaml`
- Wherever possible, write one test case `yaml` for both Android+iOS : "written-once, test both".
- For shared test tags, use the `TestTags` object.
- Important: the tests where GPX import is needed (e.g. maestro_gpx), use [platform]_upload_test_gpx_files.sh to pre-load GPX fixtures before running the tests.

### General UI rules
- **Map Camera: one move per user action.** - Avoid multiple map camera pulls and drags, use one camera animation per user action.

### Jetpack Compose - Android
- Look as native as possible - Material3
- Entry Point: `HuKiApplication` + `MainActivity` + `MainScreen`
- Naming convention for whole pages: `[X]Screen`
- Naming convention for content in pages `[X]Content` (to have stateless, previewable Composables): 
- Package for reusable UI components: `/ui/components`
- UI Package for features: `/ui/features/[feature]/`
- Use @Preview whenever possible.
- Only pass ViewModel to the hosting Screen's Composable
- UI Components: keep Composables stateless.
- Avoid fully qualified symbols in code when a normal import can be used, e.g. prefer `Alignment.CenterVertically` over `androidx.compose.ui.Alignment.CenterVertically`.
- Don't use unnecessary blank lines between UI components.
- Always use animations for UI transitions, avoid flashing transitions.
- Always respect edge-to-edge `windowInsets` for screens.
- Use icons from the official Google Font icon set: https://fonts.google.com/icons. 
  - Download the Android vector drawable directly, never hand-write path data: `https://fonts.gstatic.com/s/i/short-term/release/materialsymbolsoutlined/<icon_name>/default/24px.xml` → `res/drawable/ic_<icon_name>.xml`.
- Prefer official Material3 components instead of custom views
- Sheets opened on top of another sheet (e.g. the route planner's rename and stop search) use `secondarySheetColor` as background.
- Text fields share `HuKiTextFieldDefaults` (`ui/components`): white pill, hairline outline, light hint.
- Whenever makes sense, extract UI components to separate classes -> `@Composable` functions.
- **Wide windows** (tablets, unfolded foldables, phone landscape; `usesSidePanel()`): the standard sheets (Search, Place
  Details, Route Planner, GPX, OKT, Landscapes) open in the leading `MapSidePanel` with the same content composables
  (`MainSidePanel.kt`). Content reads `LocalIsInSidePanel` / `sheetBottomInset()` instead of the navigation bar inset.
  The Menu opens in a centered dialog with its own `NavHost` (`MENU_SHEET` in `RootNavHost.kt`); Destinations, Place
  History and GPX Collection open in the panel (`MainSidePanelLists.kt`).

### SwiftUI - iOS
- Look as native as possible - Liquid Glass
- Use dedicated Liquid Glass components and styles where possible.
- If needed, add API wrappers for Liquid Glass styles, e.g. `if #available(iOS 26, *)`
- Entry Point: `HukiApp` + `MainView`
- UI Package for features: `/UI/Views/[feature]/`
- Don't use unnecessary blank lines between UI components.
- Always use animations for UI transitions, avoid flashing transitions.
- Always respect edge-to-edge `.safeArea` for screens.
- Prefer icons from the official Apple SF Symbols icon set: https://developer.apple.com/sf-symbols/.
- Prefer official SwiftUi components instead of custom views
- Whenever makes sense, extract UI components to separate classes → E.g. `struct DestinationPreviewCard: View`
- **Wide windows** (iPad, unfolded iPhone Duo, landscape; `LayoutMode.usesSidePanel`): map-bound sheets (Search, Place Details,
  Route Planner, GPX, OKT, Landscapes) open in the leading `MapSidePanel` instead of a sheet, with the same content view
  (`MainView+SidePanel.swift`). The panel has its own `NavigationStack`, drawn over the screen's one. The Menu opens in
  a form sheet with its own navigation (`MainView+MenuSheet.swift`). Destinations, Place History and GPX Collection
  open in the panel (`MainView+SidePanelLists.swift`).

### Gradle KTS & Libraries
- Use alphabetical order in libs.versions.toml, per section.

### Good to know
- `shared/**/data/Destinations.kt`: ~3000 lines of static data, read it with `grep` / ranged reads.
  - Descriptions: `destination-descriptions` skill, validate with `tools/destinations/validate_destinations.py`.
  - `Destination.id` is the place history key: never change a shipped id (legacy ids: `Migration1To2.kt`).
  - `Destination.website`: `destination-website` skill.
- Blue Trails (OKT / RPDDK / AKT): bundled GPX in `moko-resources/files/`, sections in `OktSections.kt`. Update with the `update-blue-trail-gpx` skill.
- Educational trails: generated `edut_*.gpx` files, `generate-educational-trail-gpx` skill.
- Landscape outlines: generated GeoJSON, never edit by hand, `generate-landscape-outlines` skill.
- `tools/planning/PLANNING.md`: the live plan board (roadmap, backlog, bugs). Read it before feature or bugfix work.
- Licences: Menu → Licences lists the `Licence` enum (name, usage, link). Add a map, data source or service to both it and README's "Licence resources"; `LicencesReadmeSyncTest` fails when their links differ.

## Release / Versioning / WhatsNew
- To cut a release, bump the version, write WhatsNew notes or run fastlane, follow the `release` skill (`.claude/skills/release/SKILL.md`).
- To check how a live release performs (Crashlytics crashes, non-fatals, GA), follow the `huki-health-check` skill.
- **One version line per platform**: `androidAppVersion` / `iosAppVersion` in `version.properties`, WhatsNew under `tools/release/whatsnew/android/v<version>/` and `.../ios/v<version>/`. A platform-only release bumps only that platform.
- `WhatsNewContent.kt` (common `expect` + per-platform `actual`) and `strings_whatsnew.xml` are generated by `generateWhatsNew` — never edit them by hand.
- Keep `FeatureFlags.DEBUG_ALWAYS_SHOW_WHATSNEW` `false` on commit.
- Every Maestro flow except `maestro_whats_new.yaml` passes `arguments: { skipWhatsNew: true }` to `launchApp`. Add it to any new flow.

## Code Quality & Linting
### Android
- **Formatting:** Use **ktlint**. Refer to `.editorconfig` in the root for specific formatting rules.
- **Static Analysis:** Use **Detekt**. Strictly follow the rules defined in `tools/quality/HuKi-detekt.yml`.
### iOS
- **Formatting:** Use **SwiftLint** with `--strict` (warnings are errors) — this is what CI and the Xcode build phase run.

## Secrets
- Always check `.aiexclude`
- Secrets live in `secrets.properties` at the repo root (gitignored, `.aiexclude`d).
- `GenerateSecretsTask` generates an `expect object Secrets` with XOR-masked `actual` values per platform.
- Platform keys use an `_ANDROID` / `_IOS` suffix (`MAPBOX_ACCESS_TOKEN_*`, `LOCATION_IQ_API_KEY_*`, `GRAPHHOPPER_API_KEY_*`), exposed without it and compiled into their own platform only. Unsuffixed keys are shared.
- **Convention**: quote values in `secrets.properties`, e.g: `LOCATION_IQ_API_KEY_IOS="pk.abc123"`.
- Mapbox token is set in code (`MapboxOptions.accessToken`), never via `mapbox_access_token.xml` / `MBXAccessToken`.

### Firebase config
- `composeApp/google-services.json` and `iosApp/iosApp/GoogleService-Info.plist` are gitignored and `.aiexclude`d
- Both builds **hard-fail** without them: Gradle reports *"File google-services.json is missing"*, Xcode reports a missing build input file.
- CI injects them from the `GOOGLE_SERVICES_JSON_BASE64` / `GOOGLE_SERVICE_INFO_PLIST_BASE64` repo secrets via the `checkout-with-secrets` composite actions, so every job that builds gets them automatically.
- Regenerate a secret value with `base64 -i <file> | pbcopy`.

## Utility Scripts

### iOS
- `ios_get_booted_device_id.sh` — print the UUID of the currently booted iOS simulator.
- `ios_reset_simulator.sh` — factory-reset the booted simulator (shutdown + erase + reboot). Use for: "reset simulator", "wipe simulator", "clean simulator state".
- `ios_fix_location.sh [lat,lon]` — fix a wedged location (defaults to Dobogókő). Use when the simulator loses GPS signal.
- `ios_simulate_gpx_walk.sh <path.gpx> [speed-mps] [step]` — simulate "walking" along a GPX track by feeding its `<trkpt>` points to `simctl location start`, which interpolates between them and emits updates carrying **course + speed**, so the bearing puck and live compass work. Use `step` to thin dense tracks. Runs in the background; stop with `xcrun simctl location booted clear`. Use for: "simulate walking a route", "move location along GPX".
- `ios_remove_app.sh` — uninstall `hu.mostoha.mobile.ios.huki` from the booted simulator. Use for: "remove app", "uninstall app on iOS".
- `ios_upload_test_gpx_files.sh` — copy every `tools/gpx/*.gpx` into the iOS app's Documents container on the booted simulator. Needed for Maestro tests on iOS where GPX import is necessary.
- `ios_toggle_language.sh` — toggle the booted simulator's **global** language between Hungarian (`hu-HU`) and English (`en-US`) by writing `AppleLanguages`/`AppleLocale` to `NSGlobalDomain` (persists across app reinstalls / Xcode runs), then relaunching the app. Use for: "switch language (iOS)", "toggle language on iOS".
- `ios_toggle_app_language.sh` — toggle only HuKi's per-app language between Hungarian (`hu-HU`) and English (`en-US`) (the app's own `AppleLanguages`, like Settings → HuKi → Language), then relaunch the app. No reboot, so demo mode and the simulated location survive. Use for: "switch app language (iOS)", screenshots in both languages.
- `ios_toggle_dark_mode.sh` — toggle the booted simulator's appearance between Dark and Light mode. Use for: "toggle dark mode (iOS)".
- `ios_toggle_demo_mode.sh` — toggle a clean "demo" status bar (9:41, full Wi-Fi/cellular, 100% battery) on the booted simulator via `simctl status_bar`. Use for: "demo mode (iOS)", clean status bar for App Store screenshots.
- `ios_trigger_state_restoration.sh [simulator-udid]` — background the running app (opens Settings), terminate it like the OS would, then relaunch it so the saved session is restored. Use for: "trigger state restoration (iOS)", "simulate process death (iOS)".
- `ios_airplane_mode.sh on [minutes] | off` — switch real airplane mode on a USB-connected, unlocked physical iPhone through a small UI test runner (`tools/ios_airplane_runner`). It goes back online by itself after `[minutes]` (default 10). Use for: "airplane mode (iOS)", offline QA on an iPhone.
- `ios_run_on_device.sh [device-name]` — build, install and launch the app on a connected physical iPhone via `xcodebuild` + `devicectl`

### Android
- Start emulators embedded in Android Studio's **Running Devices** window, never as a standalone window:
  `~/Library/Android/sdk/emulator/emulator -netdelay none -netspeed full -avd <AVD> -qt-hide-window -grpc-use-token -idle-grpc-timeout 300 &`
  (add `-no-snapshot-load` for a cold boot; stop a running one with `adb -s <serial> emu kill`).
- `android_setup_emulator.sh [device-serial] [--no-reboot]` — apply the standard emulator setup: disable stylus handwriting, add Hungarian as secondary system language, switch to 3-button navigation, add the Dark theme Quick Settings tile, enable Developer options. On an emulator it also sets the AVD hardware to the host GPU, 6 GB RAM, 512 MB heap and 6 cores (software rendering and 2 GB RAM leave API 37 images laggy). Reboots at the end (the language list only applies after a restart), or cold boots an emulator whose hardware changed. Use for: "set up emulator", "configure a fresh emulator".
- `android_toggle_dark_mode.sh` — toggle the connected device/emulator's night mode. Use for: "toggle dark mode (Android)".
- `android_toggle_demo_mode.sh` — toggle SystemUI Demo Mode exactly like Developer options → System UI demo mode ("Enable demo mode" + "Show demo mode"), so SystemUI applies its own clean status bar defaults; never add manual demo broadcast overrides, they conflict with it (clock at <Android major version>:00, full Wi-Fi, full battery, no notifications — the clock differs from iOS by design). Use for: "demo mode (Android)", clean status bar for Play Store screenshots.
- `android_toggle_internet.sh` — toggle Wi-Fi + cellular data together on the connected device. Use for: "toggle internet", "go offline" / "go online" on Android (e.g. testing offline mode chore).
- `android_toggle_language.sh` — toggle the HuKi app's per-app language between Hungarian (`hu-HU`) and English (`en-US`).
- `android_trigger_state_restoration.sh [device-serial] [package]` — press Home, `am kill` the backgrounded app like the OS would, then reopen it from Recents so the saved state is restored. Defaults to the first adb device and the debug package. Use for: "trigger state restoration (Android)", "simulate process death (Android)".
- `android_upload_test_gpx_files.sh [device-serial]` — `adb push` every `tools/gpx/*.gpx` into `/sdcard/Download`. Use for: "upload test gpx files (Android)", or before running Maestro tests on Android.
- `android_offline_max_download_test.sh [device-serial] [layer-id ...]` — download the largest allowed offline area of every layer, one at a time, and print a table with the result, size and time (~20 min, ~9,750 requests per raster server; needs a device without offline areas). Details: `tools/docs/OFFLINE_MAPS.md`. Use for: "max download test", "test the tile providers", before a release.
- `android_simulate_gpx_walk.sh <path.gpx> [delay] [step]` — simulate "walking" along a GPX track by stepping the connected emulator's location (`adb emu geo fix`) through each `<trkpt>` with a delay. Use `step` to skip points on dense tracks. Requires an emulator (not a physical device). Use for: "simulate walking a route", "move location along GPX".

### Cross-platform
- `ios_screenshot_scene.sh` / `android_screenshot_scene.sh <scene> [en|hu|both] [--setup-only] [device]` — set up a store screenshot scene (demo mode, theme, location, app language, debug launch arg `screenshotScene` → `ScreenshotScene`) and capture every active screen into `tools/screenshots/raw/<device>/`. Details: `tools/screenshots/SCREENSHOTS.md`. Use for: "set scene N", "take screenshots".
- `android_run_all_maestro_tests.sh [device-serial]` — run all `.maestro/maestro_*.yaml` tests against the Android app. Defaults to the first connected adb device. Use for: "run maestro tests (Android)", "run E2E tests (Android)".
- `ios_run_all_maestro_tests.sh [simulator-udid]` — run all `.maestro/maestro_*.yaml` tests against the iOS app. Defaults to the currently booted simulator. Use for: "run maestro tests (iOS)", "run E2E tests (iOS)".
- `shared_run_route_planner_regression.sh [android|ios|both] [android-serial] [ios-udid]` — run `.maestro/regression/maestro_route_planner_camera.yaml` (open, minimize/expand by button and by swipe, select, Move, Pick on map, long-press add, remove stop) without clearing app state, while recording the screen and the device log (`device_log.txt`: logcat / the app's unified log, with `Map:` camera lines on Android). Builds a contact sheet of the settled screenshots and a frame strip per action (`shared_build_action_strips.py`, for double camera moves, sheet jumps, flashes) per platform under `build/regression/route_planner/`. Defaults to the first emulator and the booted simulator. Run it before reporting any route planner / sheet / map camera change. Use for: "route planner regression", "check the planner camera".
- `android_offline_cache_audit.sh [device-serial] [package]` / `ios_offline_cache_audit.sh [simulator-udid]` — compare the offline tile store with Mapbox's tile cache (debug builds) and report tiles the map would leave blank: stuck placeholders, stored tiles without a file, leftovers after a delete. Exits 1 on an error. Run after every offline QA scenario (`tools/docs/OFFLINE_MAPS.md`). Use for: "offline cache audit", "why is the hiking layer blank".
- `shared_run_maestro_tests.sh <APP_ID> <DEVICE_ID>` — engine that runs all `.maestro/maestro_*.yaml` tests against the given app and device, auto-uploading GPX fixtures based on whether `APP_ID` contains `.ios.` or `.android.`. Prefer the platform wrappers above, which fill in the APP_ID and booted device for you.
