import Shared
import SwiftUI

/// A list of things on the map, shown in the side panel on wide windows so the map stays visible next to it.
enum SidePanelList: Hashable {
    case destinations
    case placeHistory
    case gpxCollection

    /// Pushes the full-screen page the list continues as on a narrow window.
    func appendRoute(to path: inout NavigationPath) {
        switch self {
        case .destinations: path.append(DestinationsRoute.destinations)
        case .placeHistory: path.append(PlaceHistoryRoute.placeHistory)
        case .gpxCollection: path.append(GpxCollectionRoute.gpxCollection)
        }
    }
}

extension MainView {
    var isSidePanelListOpen: Bool {
        layoutMode.usesSidePanel && sidePanelList != nil
    }

    /// Opens the list as the side panel's first page on wide windows and as a full-screen page on narrow ones.
    func openList(_ list: SidePanelList) {
        guard layoutMode.usesSidePanel else {
            list.appendRoute(to: &navigationPath)
            return
        }
        sidePanelPath = NavigationPath()
        withAnimation(.stateChange) {
            sidePanelList = list
        }
    }

    func closeSidePanelList() {
        withAnimation(.stateChange) {
            sidePanelList = nil
        }
    }

    /// The lists pushed on the side panel's stack, e.g. by Search's "See all".
    func sidePanelListDestinations(_ content: some View) -> some View {
        content
            .navigationDestination(for: DestinationsRoute.self) { _ in
                sidePanelListPage(.destinations)
            }
            .navigationDestination(for: PlaceHistoryRoute.self) { _ in
                sidePanelListPage(.placeHistory)
            }
            .navigationDestination(for: GpxCollectionRoute.self) { _ in
                sidePanelListPage(.gpxCollection)
            }
            .navigationDestination(for: GpxGuideRoute.self) { _ in
                GpxGuideView()
            }
    }

    // A picked item opens its sheet, which takes the list's place in the panel
    @ViewBuilder
    func sidePanelListPage(_ list: SidePanelList, onClose: (() -> Void)? = nil) -> some View {
        switch list {
        case .destinations:
            DestinationsView(
                onShowOnMap: { destination in
                    viewModel.onEvent(event: MainUiEventsSearchDestinationSelected(destination: destination))
                },
                onOpenRoute: { destination in
                    viewModel.onEvent(event: MainUiEventsDestinationRouteSelected(id: destination.id))
                },
                onClose: onClose
            )
        case .placeHistory:
            PlaceHistoryView(
                onOpenPlace: { osmType, osmId in
                    viewModel.onEvent(event: MainUiEventsHistoryPlaceSelected(osmType: osmType, osmId: osmId))
                },
                onClose: onClose
            )
        case .gpxCollection:
            GpxCollectionView(
                onOpenTutorial: { sidePanelPath.append(GpxGuideRoute.gpxGuide) },
                onOpenGpx: { uri in
                    viewModel.onEvent(event: GpxUiEventsGpxFileReopened(uri: uri))
                },
                onOpenRoutePlanner: { uri in
                    viewModel.onEvent(event: GpxUiEventsGpxReplanRequested(uri: uri))
                },
                onClose: onClose
            )
        }
    }
}
