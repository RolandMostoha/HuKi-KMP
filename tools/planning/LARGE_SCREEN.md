# Large screens: iPad, iPhone Duo, foldables, landscape

Goal: on wide windows the map stays visible next to the content, like Apple Maps on iPad. Before this work every sheet
opened as a centered form sheet in the middle of the iPad screen and covered the map.

## TL;DR

- **Hybrid**: native sheets on narrow windows (unchanged), a custom **side panel** on the leading edge on wide windows.
  Each feature's content view is the same in both.
- The switch is the **window**, never the device: iPad, Stage Manager, the unfolded iPhone Duo, Android tablets /
  foldables and **phone landscape** get the panel. A narrow iPad Split View keeps the sheets.
- The shared `Sheet` model and `MainSession` don't change. Camera padding gets a side-panel branch in the platform
  mappers.
- Reading pages (Menu, Settings, guides) are not map content: they open in a centered sheet, App Store style.

## Screens

Status per screen on wide windows. `[x]` done, `[ ]` left, `–` stays as it is.

| iOS   | Android | Screen                                           | Wide window                                                               | Phase |
|-------|---------|--------------------------------------------------|---------------------------------------------------------------------------|-------|
| `[x]` | `[x]`   | Search                                           | side panel                                                                | 1     |
| `[x]` | `[x]`   | Place Details                                    | side panel, measured height                                               | 1     |
| `[x]` | `[x]`   | Route Planner + Round-trip Wizard                | side panel, measured height; session kept across sheet ↔ panel            | 2     |
| `[x]` | `[x]`   | GPX Details                                      | side panel                                                                | 2     |
| `[x]` | `[x]`   | OKT sections                                     | side panel                                                                | 2     |
| `[x]` | `[x]`   | Landscapes                                       | side panel, no collapse on select                                         | 2     |
| `[x]` | `[x]`   | Menu                                             | centered sheet with its own navigation                                    | 3     |
| `[x]` | `[x]`   | Settings, guides, Licences, LocationIQ           | pushed inside the Menu sheet                                              | 3     |
| `[x]` | –       | Floating controls on the Duo cover screen        | clear of the side status bar (portrait) and the corner camera (landscape) | 3     |
| `[x]` | `[x]`   | Place History (Search "See all", Menu)           | side panel: pushed over Search, or the panel's first page                 | 4a    |
| `[x]` | `[x]`   | GPX Collection (Search, GPX layer menu, Menu)    | side panel: pushed over Search, or the panel's first page                 | 4a    |
| `[x]` | `[x]`   | Destinations (Search "See all", Discover "List") | side panel: pushed over Search, or the panel's first page                 | 4a    |
| `[x]` | `[x]`   | Lists: fit at 380 pt                             | GPX Collection rows and picker, Destinations tabs, with long values / HU  | 4c    |
| `[x]` | –       | OKT / Landscapes resume buttons, GPX controls    | follow the Duo corner camera rule like the other floating controls        | 7     |
| –     | –       | Layer settings                                   | sheet: bottom-anchored, the live map stays visible above it               | –     |
| –     | –       | What's New, alerts, file picker, share sheets    | system / centered sheet                                                   | –     |

## Phases

| Status | Phase | Task                                                                                            |
|--------|-------|-------------------------------------------------------------------------------------------------|
| `[x]`  | 1     | iOS: wide-window rule, `MapSidePanel`, camera insets; Search and Place Details in the panel     |
| `[x]`  | 2     | iOS: Route Planner (+ Wizard), GPX, OKT, Landscapes in the panel; drop the `isPad` detent cases |
| `[x]`  | 3     | iOS: panel navigation stack, Menu sheet, iPhone Duo cover screen insets                         |
| `[x]`  | 4a    | iOS: Destinations, Place History, GPX Collection in the panel from every entry point            |
| –      | 4b    | Dropped: back from a picked item to its list                                                    |
| `[x]`  | 4c    | iOS: the lists' layouts at 380 pt                                                               |
| `[x]`  | 7     | iOS: cleanup: OKT / Landscapes plain toolbar, drop `SheetNavigationContainer`                   |
| `[x]`  | 8     | Android: the same panel and rules, the Menu dialog and the lists in the panel                   |
| `[ ]`  | 9     | Foldable postures: Android `FoldingFeature` hinge avoidance, iPhone Duo fold / unfold pass      |

### Phase 3: panel navigation stack, Menu sheet, Duo cover screen (done)

- The panel is an overlay on `MainView`'s `NavigationStack`, hidden while a full-screen page is pushed there, with its
  own `NavigationStack` and path, so its toolbar stays in the panel. A pushed page gets the full height.
- Menu (`MainView+MenuSheet.swift`): a form sheet (`Dimens.menuSheetSize`) with its own `NavigationStack`. Picking
  something that opens on the map (Route planner, Wizard, Discover, Layer settings, a GPX, a place) closes the sheet
  first and sends the event once it is gone, as a sheet cannot be presented while another is dismissing.
  - Rejected: the Menu as the panel root with its pages in a form sheet; the flow jumped between two surfaces.
- iPhone Duo cover screen: the system insets a whole side for a status bar or camera that only covers one end of it.
  - Portrait: controls and sheets below the side status bar ignore the trailing inset (`ignoresSideStatusBarInset`).
  - Landscape: one side is inset, the other is 0 (`CornerCutout`). A leading inset is a top-leading camera, a trailing
    one a bottom-trailing camera. The controls take the full width; the FABs lift above a bottom-trailing camera.

### Phase 4: lists in the panel

Destinations, Place History and GPX Collection are places on the map, so on wide windows they live in the side panel
whatever opened them, and the map stays visible next to them. Phone: full-screen pages, as before.

#### 4a: the lists in the panel (done)

- Search "See all" pushes the list on the panel's stack over Search, so going back returns to Search.
- Discover "List", the GPX layer menu's "Show all" and the Menu's GPX Collection / Place History open the list as
  the panel's first page (`SidePanelList`, `openList` in `MainView+SidePanelLists.swift`), with a close button. The
  Menu sheet closes first.
- Picking an item opens its sheet (Place Details, GPX, planner), which takes the list's place.
- While a list is the panel's first page, the floating controls hide like they do for a sheet.
- A window that narrows with a list open continues it as the full-screen page.

#### 4b: back to the list (dropped)

- Tried: a picked item's card pushed over the list, its close button turned into a back button. Dropped, because the
  card could no longer be closed (a GPX track closed with it), only taken back to the list.
- Picking an item ends the browsing, like on the phone. A card with both back and close is the option if browsing is
  missed.

#### 4c: fit at 380 pt (done)

- Checked on the iPad and on the iPhone in landscape, in English and Hungarian: GPX Collection's rows and its
  Date / Distance / Landscape picker, Destinations' tabs and title fit at 380 pt, so no change was needed.
- The destination preview stays as it is: centered over the screen, like a SwiftUI preview.

### Phase 7: cleanup (done)

- OKT / Landscapes use a plain `.toolbar` again. `sheetNavigationStack()` wraps them in a `NavigationStack` as a sheet;
  in the side panel the panel's own stack hosts the toolbar. `SheetNavigationContainer` is gone.

### Phase 8: Android (done)

- `usesSidePanel()` (`ui/components/MapSidePanel.kt`): width at least medium (600 dp), from `currentWindowAdaptiveInfo()`.
- `MainSidePanel.kt` hosts the standard sheets (`Sheet.isStandard()`) in `MapSidePanel` with the same content
  composables; the bottom sheet stays hidden and its swipe-dismiss check skips that hide. `LocalIsInSidePanel` hides
  the drag handles, drops the navigation bar inset (`sheetBottomInset()`) and the Landscapes header drag.
- The route planner keeps one call site and one `ViewModelStoreOwner` for the sheet and the panel, so a resize keeps
  its session.
- Camera: `ContentPadding.toEdgeInset(sidePanelInset)` uses `Dimens.sidePanelContentPadding`, like iOS.
- Wide windows put the search bar bottom-start with a fixed width, like landscape.
- Checked on the Pixel Tablet, the unfolded Pixel 10 Pro Fold and the Pixel 10a in landscape (Search, Place Details,
  planner, GPX, OKT, Landscapes); Pixel 10a portrait unchanged.
- Short windows (phone landscape): the planner scrolls the block between its header and its stats / Save as one
  (`RoutePlannerContent(isCompact)`), as the stop list alone would get only a sliver of the height.
- Search keeps the panel's full height with the keyboard up (`SidePanelArea` leaves out the IME inset); its results
  scroll above the keyboard.
- Menu (`RootNavHost.kt`): wide windows open the `MENU_SHEET` dialog (`Dimens.MenuSheetWidth` / `MenuSheetHeight`)
  with its own `NavHost` of the Menu pages (`menuPages`), shared with the phone's root graph. Map actions set the Main
  entry's `savedStateHandle` and pop to Main, which closes the dialog. A window narrowed with it open gets it at full
  size.
- Lists (`MainSidePanelLists.kt`): `SidePanelListController` opens Destinations, Place History and GPX Collection in
  the panel on wide windows and navigates to their pages on narrow ones. Search's "See all" pushes the list over Search
  (back arrow, Search stays composed under it); Discover, the GPX layer menu and the Menu open it as the panel's first
  page (close button, floating controls hidden). A picked item's sheet takes its place; a narrowed window continues it
  as the full-screen page; it survives process death (`rememberSaveable`).
- Checked: restoration (OKT, Destinations) on the tablet, rotation with a panel / list / the Menu open on the phone,
  dark mode on the tablet and the phone.
- Camera re-fit on a layout change (fold, rotation, resize): the open sheet's last fit is framed again around the
  panel or the sheet, unless the map moved since. Android: a fold recreates the activity, so `MainViewModel` keeps the
  fit and replays it on `MapLayoutChanged`; a gesture sends `MapMovedByUser`. iOS: the map keeps the fit with the
  viewport it set (`MapView+CameraFit.swift`) and applies it again on a size or panel change while the viewport is
  still that one. A restored session's camera is no fit.
- iOS camera padding: the map adds the safe area itself, so the panel inset leaves it out.

## Wide-window rule

One helper per platform:

- **iOS**: `LayoutMode.usesSidePanel` (`UI/Extensions/AdaptiveLayout.swift`) = regular width and height (`isPad`) or
  compact height (`isLandscape`).
- **Android**: `usesSidePanel()` = `WindowSizeClass` from `currentWindowAdaptiveInfo()` at least medium width (600 dp):
  tablets in both orientations (like iPad), unfolded foldables and phone landscape.

## Architecture (iOS, as built)

- `MainView+SidePanel.swift`: `isSidePanelSheet(_:)` picks the panel sheets, `nativeSheetBinding` hides them from the
  native `.sheet`, and `sidePanelLayer` draws `MapSidePanel` with the same `sheetContent(for:)` as the sheet.
- Panel height: content-sized sheets (planner, GPX, Place Details) pass a measured height, as a `NavigationStack` takes
  all the height it is offered; the rest get the full height.
- The panel ends at the bottom safe area, so its content still sees the screen's bottom inset. A content-sized view
  must not subtract it or let a `ScrollView` add it as a margin (`isInSidePanel`).
- Camera padding: the shared `ContentPadding` enum stays; `edgeInsets(...)` in `MapboxMapper.swift` has a side-panel
  branch (leading inset = panel width + margin). Still one camera move per user action.
- State restoration: unchanged, the restored `Sheet` renders in the panel. Pushed panel pages are not restored.
- Android plan: `BottomSheetScaffold` + `MainModalBottomSheet` in `MainScreen.kt` move behind a host that picks the
  bottom sheet or the panel. The `sheetState.hide()` calls in the content event lambdas move into the host, so content
  composables only emit events.

## Why hybrid

- Both platforms' adaptive APIs swap the container and keep the content (`NavigationSplitView`, `.popover`,
  `.inspector`, Material3 adaptive scaffolds).
- A single custom component would also have to rebuild the phone bottom sheet: drag / scroll handling, detents,
  keyboard avoidance, accessibility focus, predictive back, Liquid Glass styling. That's the harder half, and it would
  put phones (most users) at risk.
- Neither platform has a floating side sheet, so the panel is the one custom piece. It's simpler than a bottom sheet:
  no swipe-to-dismiss, and the keyboard doesn't push it up.

## Decisions

- Back from a picked item to the list (Apple Maps style)? No for now; closing returns to the map, like the phone.
- Layers and Layer settings stay sheets: a popover is too cramped for the tiles, and Layer settings already keeps the
  map visible.

## Verification

| Status | Check                                                                                                  |
|--------|--------------------------------------------------------------------------------------------------------|
| `[x]`  | iPad 13" simulator: every panel sheet, the Menu sheet flows                                            |
| `[x]`  | iPhone portrait unchanged: Maestro Menu, Settings, guides, Support, Place History; planner regression  |
| `[x]`  | iPhone Duo cover screen: portrait and both landscape orientations                                      |
| `[ ]`  | iPad 11", narrow iPad Split View (falls back to sheets), iPhone landscape                              |
| `[ ]`  | Unfolded iPhone Duo, fold / unfold with a panel open                                                   |
| `[ ]`  | Full Maestro suite on an iPad simulator; TestTags stay on the panel content                            |
| `[ ]`  | Rotation with the panel open, state restoration, VoiceOver focus when the panel opens                  |
| `[ ]`  | Dark mode, keyboard with Search in the panel                                                           |
| `[x]`  | Android: Pixel 10a (portrait, landscape), Pixel Tablet, Pixel 10 Pro Fold unfolded                     |

Run `shared_run_route_planner_regression.sh` on the touched platforms for every planner or panel change: no double
camera moves, no sheet / panel jumps.
