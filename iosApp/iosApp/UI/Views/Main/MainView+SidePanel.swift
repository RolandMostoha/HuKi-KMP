import Shared
import SwiftUI

extension MainView {
    /// True when the sheet opens in the leading side panel instead of a native sheet.
    func isSidePanelSheet(_ sheet: Sheet?) -> Bool {
        layoutMode.usesSidePanel && Self.opensInSidePanel(sheet)
    }

    /// True for the sheets that open in the side panel on wide windows.
    static func opensInSidePanel(_ sheet: Sheet?) -> Bool {
        guard let sheet else { return false }
        switch onEnum(of: sheet) {
        case .search, .placeDetails, .routePlanner, .gpx, .okt, .landscapes, .hikingTrails, .offlineDownload:
            return true
        case .layers, .whatsNew, .discover, .mapLabelScale, .hikingLayerSettings, .offlineAreaDraw, .aiRoutePlanner:
            return false
        }
    }

    // OKT and Landscapes put their header in the toolbar; the other sheets draw their own
    private static func hasToolbar(_ sheet: Sheet) -> Bool {
        switch onEnum(of: sheet) {
        case .okt, .landscapes: true
        default: false
        }
    }

    /// Leading map width the side panel covers past the safe area, which the map adds to its camera padding itself.
    var sidePanelMapInset: CGFloat {
        guard layoutMode.usesSidePanel else { return 0 }
        return Dimens.sidePanelMargin + Dimens.sidePanelWidth
    }

    var cornerCutout: CornerCutout? {
        CornerCutout(insets: safeAreaInsets, isLandscape: isLandscape)
    }

    /// The sheet presented natively; side panel sheets are left out.
    func nativeSheetBinding(uiState: MainUiState) -> Binding<Sheet?> {
        Binding(
            get: { isSidePanelSheet(uiState.sheet) || uiState.sheet is Sheet.OfflineAreaDraw ? nil : uiState.sheet },
            set: { newValue in
                guard newValue == nil, let dismissed = presentedSheet else { return }
                presentedSheet = nil
                // Unfolding or rotating dismisses the sheet before this binding sees the wide layout, so the check
                // waits for it: a sheet moving into the side panel keeps its content
                DispatchQueue.main.async {
                    guard !(currentLayout.usesSidePanel && Self.opensInSidePanel(dismissed)) else { return }
                    viewModel.onEvent(event: MainUiEventsSheetSwipeDismissed(sheet: dismissed))
                }
            }
        )
    }

    /// Drawn over the screen's NavigationStack rather than inside it, so the panel's own stack keeps its toolbar.
    var sidePanelLayer: some View {
        Observing(viewModel.uiState) { uiState in
            sidePanel(uiState: uiState)
        }
    }

    @ViewBuilder
    private func sidePanel(uiState: MainUiState) -> some View {
        let root = sidePanelRoot(uiState: uiState)
        ZStack(alignment: .bottomLeading) {
            if let root {
                MapSidePanel(height: sidePanelHeight(for: root)) {
                    NavigationStack(path: $sidePanelPath) {
                        sidePanelListDestinations(sidePanelRootContent(root, uiState: uiState))
                            .containerBackground(.clear, for: .navigation)
                    }
                }
                .id(root.id)
                .transition(.move(edge: .leading).combined(with: .opacity))
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .bottomLeading)
        .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { height in
            sidePanelAvailableHeight = height
        }
        .padding(.leading, Dimens.sidePanelMargin)
        .padding(.top, 8)
        // Kept while a full-screen page is pushed, so the panel's content and state survive the round trip
        .opacity(navigationPath.isEmpty ? 1 : 0)
        .allowsHitTesting(navigationPath.isEmpty)
        .accessibilityHidden(!navigationPath.isEmpty)
        .animation(.stateChange, value: root?.id)
        .onChange(of: uiState.sheet?.id) {
            sidePanelPath = NavigationPath()
            // An item picked from a list opens on the map in the list's place
            if isSidePanelSheet(uiState.sheet) {
                sidePanelList = nil
            }
            // A sheet opened from outside, like an incoming GPX file, cannot be presented over the Menu sheet
            if uiState.sheet != nil, menuSheet.isPresented {
                menuSheet.isPresented = false
            }
            // A planner opened later starts from its own stops, not the closed one's session
            if let sheet = uiState.sheet, case .routePlanner = onEnum(of: sheet) { return }
            routePlannerLiveSession.clear()
        }
        .onChange(of: layoutMode.usesSidePanel, initial: true) { _, usesSidePanel in
            currentLayout.usesSidePanel = usesSidePanel
            #if DEBUG
            // A screenshot scene frames its camera for the layout
            if AppLaunchConfig.shared.screenshotScene != nil {
                viewModel.onEvent(event: MainUiEventsMapLayoutChanged(usesSidePanel: usesSidePanel))
            }
            #endif
            // A narrowed window has no panel, so an open list continues as the full-screen page
            guard !usesSidePanel, let list = sidePanelList else { return }
            sidePanelList = nil
            list.appendRoute(to: &navigationPath)
        }
    }

    private func sidePanelRoot(uiState: MainUiState) -> SidePanelRoot? {
        if let sheet = uiState.sheet, isSidePanelSheet(sheet) {
            return .sheet(sheet)
        }
        guard layoutMode.usesSidePanel, let list = sidePanelList else { return nil }
        return .list(list)
    }

    @ViewBuilder
    private func sidePanelRootContent(_ root: SidePanelRoot, uiState: MainUiState) -> some View {
        switch root {
        case .sheet(let sheet):
            sheetContent(for: sheet, uiState: uiState)
                .toolbar(Self.hasToolbar(sheet) ? .automatic : .hidden, for: .navigationBar)
        case .list(let list):
            sidePanelListPage(list, onClose: closeSidePanelList)
        }
    }

    // A NavigationStack takes all the height it is offered, so content-sized sheets pass their measured height
    private func sidePanelHeight(for root: SidePanelRoot) -> MapSidePanelHeight {
        guard sidePanelPath.isEmpty, case .sheet(let sheet) = root else { return .full }
        switch onEnum(of: sheet) {
        case .routePlanner:
            return .fixed(routePlannerSheetHeight + Dimens.sidePanelBottomPadding)
        case .gpx:
            return .fixed(gpxExpandedHeight)
        case .placeDetails:
            return .fixed(placeDetailsHeight + Dimens.sidePanelBottomPadding)
        case .hikingTrails:
            return .fixed(hikingTrailsHeight + Dimens.sidePanelBottomPadding)
        case .offlineDownload:
            return .fixed(offlineDownloadHeight)
        default:
            return .full
        }
    }
}

private enum SidePanelRoot {
    case sheet(Sheet)
    case list(SidePanelList)

    var id: String {
        switch self {
        case .sheet(let sheet): sheet.id
        case .list(let list): "list_\(list)"
        }
    }
}
