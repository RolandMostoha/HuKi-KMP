@preconcurrency import MapboxMaps
import Shared
import SwiftUI

extension MapView {
    var overlaysMapContent: OverlaysMapContent {
        OverlaysMapContent(baseLayer: uiState.mapUiState.baseLayer,
                           overlays: uiState.mapUiState.visibleOverlays,
                           tileScale: uiState.mapUiState.tileScale,
                           offlineTileUrls: uiState.mapUiState.offlineOverlayTileUrls,
                           hasOfflineBaseMap: uiState.mapUiState.offlineBaseMapTileUrl != nil,
                           isDarkMode: isDarkMode,
                           hikingLayerSettings: uiState.mapUiState.hikingLayerSettings,
                           highlightedTrailRouteIds: uiState.mapUiState.highlightedTrailRouteIds.map(\.int64Value),
                           onHikingTrailClicked: { handleHikingTrailTap(routesJson: $0) })
    }

    /// Draws each jel sign stack the first time the style asks for it.
    func addJelStackImagesOnDemand(map: MapboxMap?) async {
        guard let map else { return }
        // The image must be added inside the callback, before the style gives up on it
        let imageRequests = AsyncStream<Void> { continuation in
            let cancelable = map.onStyleImageMissing.observe { event in
                JelStackImage.addIfJelStack(imageId: event.imageId, to: map)
            }
            continuation.onTermination = { _ in cancelable.cancel() }
        }
        for await _ in imageRequests {}
    }
}
