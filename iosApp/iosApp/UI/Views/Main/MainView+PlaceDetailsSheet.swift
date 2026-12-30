import Shared
import SwiftUI

extension MainView {
    @ViewBuilder
    func placeDetailsSheet(uiState: MainUiState) -> some View {
        if let placeDetails = uiState.mapUiState.placeDetails {
            PlaceDetailsSheetView(
                strings: strings,
                placeDetails: placeDetails,
                routePlanStopCount: uiState.mapUiState.routeStops.count,
                onRoutePlanClick: {
                    viewModel.onEvent(event: MainUiEventsPlaceDetailsRoutePlanClicked())
                },
                onMapsNavigationClick: {
                    viewModel.onEvent(event: MainUiEventsPlaceDetailsMapsNavigationClicked())
                },
                onOfflineAreaClick: {
                    viewModel.onEvent(event: OfflineAreaUiEventsPlaceDetailsOfflineAreaClicked())
                },
                onDismissRequest: {
                    viewModel.onEvent(event: MainUiEventsPlaceDetailsCloseClicked())
                },
                onHeightChange: updatePlaceDetailsExpandedHeight,
                onCollapsedHeightChange: updatePlaceDetailsCollapsedHeight
            )
            .presentationDetents(
                [placeDetailsCollapsedDetent, placeDetailsExpandedDetent],
                selection: $placeDetailsDetent
            )
            .presentationDragIndicator(.visible)
            .presentationBackgroundInteraction(.enabled)
            .presentationContentInteraction(.resizes)
            .onChange(of: placeDetails.location, initial: true) {
                placeDetailsDetent = placeDetailsCollapsedDetent
            }
        } else {
            EmptyView()
        }
    }

    private var placeDetailsCollapsedDetent: PresentationDetent {
        .height(placeDetailsCollapsedHeight)
    }

    private var placeDetailsExpandedDetent: PresentationDetent {
        .height(placeDetailsHeight)
    }

    private func updatePlaceDetailsCollapsedHeight(_ height: CGFloat) {
        let height = height.rounded()
        guard height != placeDetailsCollapsedHeight else { return }
        let wasCollapsed = placeDetailsDetent == placeDetailsCollapsedDetent
        placeDetailsCollapsedHeight = height
        if wasCollapsed {
            placeDetailsDetent = placeDetailsCollapsedDetent
        }
    }

    private func updatePlaceDetailsExpandedHeight(_ height: CGFloat) {
        let height = height.rounded()
        guard height != placeDetailsHeight else { return }
        let wasExpanded = placeDetailsDetent == placeDetailsExpandedDetent
        placeDetailsHeight = height
        if wasExpanded {
            placeDetailsDetent = placeDetailsExpandedDetent
        }
    }
}
