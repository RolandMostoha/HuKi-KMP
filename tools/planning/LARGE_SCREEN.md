# Large screens: iPad, iPhone Duo, foldables, landscape

Goal: on wide windows the map stays visible next to the content, like Apple Maps on iPad. Today
every sheet opens as a centered form sheet in the middle of the iPad screen and covers the map.

## TL;DR

- **Hybrid**: native sheets on narrow windows (unchanged), a custom **side panel** on the leading
  edge on wide windows. Each feature's content view is the same in both.
- The switch is the **window**, never the device: iPad, Stage Manager, the unfolded iPhone Duo,
  Android tablets / foldables and **phone landscape** get the panel. A narrow iPad Split View keeps
  the sheets.
- One decision point per platform (`MapSheetHost`). Features don't know which container they are in.
- The shared `Sheet` model and `MainSession` don't change. Camera padding gets a side-panel branch
  in the platform mappers.
- Map-bound content first: Route Planner, Place Details, Search.

## Why hybrid

- Both platforms' adaptive APIs swap the container and keep the content (`NavigationSplitView`,
  `.popover`, `.inspector`, Material3 adaptive scaffolds).
- A single custom component would also have to rebuild the phone bottom sheet: drag / scroll
  handling, detents, keyboard avoidance, accessibility focus, predictive back, Liquid Glass styling.
  That's the harder half, and it would put phones (most users) at risk.
- Neither platform has a floating side sheet (SwiftUI `.sheet` is always centered on regular width,
  and Compose Material3 has no side sheet), so the panel is the one custom piece. It's simpler than
  a bottom sheet: no swipe-to-dismiss, and the keyboard doesn't push it up.

## Wide-window rule

One helper per platform:

- **iOS**: `LayoutMode.usesSidePanel` (`UI/Extensions/AdaptiveLayout.swift`) = regular width
  (`isPad`) **or** a landscape map viewport (`AdaptiveLayout.isLandscapeViewport`).
- **Android**: `WindowSizeClass` from `currentWindowAdaptiveInfo()`: expanded width, or medium width
  in landscape. Needs `androidx.compose.material3.adaptive`; check the material3 version ceiling
  first.

## Inventory, prioritised by map UX

| Prio | Sheet / screen                                          | Today                                                      | Wide target                                                        | Why                                                              |
|------|---------------------------------------------------------|------------------------------------------------------------|--------------------------------------------------------------------|------------------------------------------------------------------|
| P0   | Route Planner (+ Round-trip Wizard)                     | standard sheet, custom detents, map inset                  | panel, full height; stop search and rename pushed inside the panel | user edits the route on the map; fixes the landscape planner bug |
| P0   | Place Details                                           | standard sheet, content height                             | panel, compact height                                              | the pin stays visible next to the card                           |
| P0   | Search                                                  | `.large` sheet / full standard sheet                       | panel at the top, the search bar is its header                     | the keyboard no longer covers the results                        |
| P1   | GPX Details                                             | standard sheet, collapsed / expanded, `isPad` special case | panel; the `isPad` detent special cases go                         | track and elevation stay visible                                 |
| P1   | OKT sections                                            | standard list sheet                                        | panel, scrollable list                                             | the selected section is highlighted on the map                   |
| P1   | Landscapes                                              | standard list sheet, collapses on select                   | panel, no collapse needed                                          | the selection is shown on the map                                |
| P2   | Layers                                                  | modal sheet (`layersPadDetentHeight` on iPad)              | **popover** from the layers button                                 | the map shows the layer change live                              |
| P2   | Map label scale                                         | modal sheet with background interaction                    | popover / small panel                                              | the scale is tuned while looking at the map                      |
| P3   | Destinations, Place History, GPX Collection ("See all") | full-screen NavigationStack push                           | pushed **inside the panel** (Apple Maps "Recents >")               | the item opens on the map, no detour through a full-screen list  |
| –    | Discover, What's New                                    | modal sheet                                                | centered form sheet (as today)                                     | not tied to the map                                              |
| –    | Menu, Settings, Licences, Support, guides, LocationIQ   | full-screen push with `readableWidth`                      | unchanged                                                          | not map content                                                  |

Floating controls: on wide windows the search bar sits where the panel opens. FABs and zoom stay on
the trailing side, with more padding on iPad.

## Architecture

- **iOS**: the single `.sheet(item:)` in `MainView.swift` and `sheetContent(for:)` in
  `MainView+Sheets.swift` become a `mapSheetHost(sheet:content:)` modifier that picks `.sheet` or
  `MapSidePanel`.
  - The detent modifiers (`presentationDetents`, `presentationBackgroundInteraction`,
    `presentationDragIndicator`) move from the per-sheet builders to the host's sheet branch.
  - The route planner detent logic in `MainView+RoutePlannerSheet.swift` stays on the sheet path
    only.
- **Android**: `BottomSheetScaffold` + `MainModalBottomSheet` in `MainScreen.kt` move behind a
  `MapSheetHost`. The `sheetState.hide()` calls in the content event lambdas move into the host, so
  content composables only emit events.
- **Camera padding**: the shared `ContentPadding` enum stays. The platform mappers
  (`edgeInsets(...)` in iOS `Model/Mapper/MapboxMapper.swift`, `toEdgeInset(...)` in Android
  `model/mapper/MapboxMapper.kt`) get a side-panel branch: leading inset = panel width + margin,
  next to the existing `isLandscape` branches. Still one camera move per user action.
- **State restoration**: no change. The restored `Sheet` renders in the panel instead.
- **New components**: `MapSidePanel` (iOS `UI/Components`, Android `ui/components`) and in-panel
  navigation for secondary content (planner stop search / rename, "See all" lists).

## Phases

| Status | Phase | Task                                                                                                        |
|--------|-------|-------------------------------------------------------------------------------------------------------------|
| `[ ]`  | 1     | iOS: wide-window helper, `MapSheetHost`, `MapSidePanel`; Place Details + Search in the panel, camera insets |
| `[ ]`  | 2     | iOS: Route Planner (+ Wizard), GPX, OKT, Landscapes in the panel; drop the `isPad` detent special cases     |
| `[ ]`  | 3     | iOS: Layers / Label scale as popovers; "See all" lists pushed inside the panel                              |
| `[ ]`  | 4     | Android: `MapSheetHost` on the same rules, then tablet / landscape Previews                                 |
| `[ ]`  | 5     | Foldable postures (Android `FoldingFeature` hinge avoidance); iPhone Duo pass once a simulator exists       |

## Verification per phase

- iPad simulator (13" and 11"), narrow iPad Split View (falls back to sheets), iPhone landscape;
  iPhone portrait unchanged.
- Pixel 10 emulator, plus a tablet / foldable AVD for phase 4.
- `shared_run_route_planner_regression.sh` on the touched platforms: no double camera moves, no
  sheet / panel jumps.
- Maestro run on an iPad simulator; TestTags stay on the panel content.
- Dark mode, rotation with the panel open, state restoration, VoiceOver / TalkBack focus when the
  panel opens, keyboard with Search.
