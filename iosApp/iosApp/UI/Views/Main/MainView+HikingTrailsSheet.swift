import Shared
import SwiftUI

extension MainView {
    func hikingTrailsSheet(_ sheet: Sheet.HikingTrails) -> some View {
        HikingTrailsSheetView(
            strings: strings,
            routes: sheet.routes,
            selectedRouteId: sheet.selectedRouteId?.int64Value,
            onRouteClicked: { route in
                viewModel.onEvent(event: HikingTrailsUiEventsHikingTrailRouteClicked(routeId: route.id))
            },
            onSymbolClicked: {
                viewModel.onEvent(event: HikingTrailsUiEventsHikingTrailSymbolClicked.shared)
            },
            onDismissRequest: {
                viewModel.onEvent(event: HikingTrailsUiEventsHikingTrailsCloseClicked.shared)
            },
            onHeightChange: { height in
                hikingTrailsHeight = height
            }
        )
        .presentationDetents([.height(hikingTrailsHeight)])
        .presentationDragIndicator(.visible)
        .presentationBackgroundInteraction(.enabled)
    }
}
