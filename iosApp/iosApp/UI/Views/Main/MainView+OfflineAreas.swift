import Shared
import SwiftUI

extension MainView {
    func offlineAreasDestination(_ content: some View) -> some View {
        content.navigationDestination(for: OfflineAreasRoute.self) { _ in
            OfflineAreasView(
                onOpenArea: { uri in
                    viewModel.onEvent(event: GpxUiEventsGpxOfflineAreaOpened(uri: uri))
                    navigationPath = NavigationPath()
                },
                onOpenManualArea: { name, sourceReference in
                    viewModel.onEvent(event: OfflineAreaUiEventsManualOfflineAreaOpened(
                        name: name,
                        sourceReference: sourceReference
                    ))
                    navigationPath = NavigationPath()
                },
                onDrawArea: {
                    viewModel.onEvent(event: OfflineAreaUiEventsOfflineAreaDrawClicked.shared)
                    navigationPath = NavigationPath()
                },
                onOpenGuide: { navigationPath.append(OfflineGuideRoute.offlineGuideFromOfflineAreas) }
            )
        }
        .navigationDestination(for: OfflineGuideRoute.self) { route in
            OfflineGuideView(
                onGpxCollectionClicked: openGpxCollectionFromPage,
                onOfflineAreasClicked: { openOfflineAreas(from: route, path: &navigationPath) }
            )
        }
    }

    func openOfflineAreas(from route: OfflineGuideRoute, path: inout NavigationPath) {
        switch route {
        case .offlineGuide: path.append(OfflineAreasRoute.offlineAreas)
        case .offlineGuideFromOfflineAreas: path.removeLast()
        }
    }

    private func openGpxCollectionFromPage() {
        // The side panel is behind the pages
        if layoutMode.usesSidePanel {
            navigationPath = NavigationPath()
        }
        openList(.gpxCollection)
    }
}

extension MainView {
    @ViewBuilder
    func offlineAreaDrawLayer(uiState: MainUiState) -> some View {
        if let sheet = uiState.sheet as? Sheet.OfflineAreaDraw {
            OfflineAreaDrawOverlay(
                sheet: sheet,
                mapUiState: uiState.mapUiState,
                sidePanelInset: sidePanelMapInset,
                safeAreaInsets: safeAreaInsets,
                onPanelHeightChange: { offlineAreaDrawPanelHeight = $0 },
                onDownloadStarted: { bounds in
                    viewModel.onEvent(event: OfflineAreaUiEventsOfflineAreaDrawDownloadStarted(bounds: bounds))
                },
                onLayoutChanged: {
                    viewModel.onEvent(event: OfflineAreaUiEventsOfflineAreaDrawLayoutChanged.shared)
                },
                onClose: {
                    viewModel.onEvent(event: OfflineAreaUiEventsOfflineAreaDrawClosed.shared)
                },
                onZoomOut: { mapZoomOutController.zoomOut(by: $0) },
                onManageAreas: {
                    viewModel.onEvent(event: OfflineAreaUiEventsOfflineAreaDrawClosed.shared)
                    navigationPath.append(OfflineAreasRoute.offlineAreas)
                }
            )
            .transition(.opacity)
        }
    }

    func mapListSheetHeight(uiState: MainUiState) -> CGFloat {
        if uiState.sheet is Sheet.OfflineAreaDraw { return offlineAreaDrawPanelHeight }
        return uiState.mapUiState.landscapes != nil ? landscapesDetentHeight : oktDetentHeight
    }
}
