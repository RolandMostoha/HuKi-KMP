import Shared

extension MapView {
    func handleMapTap() -> Bool {
        onMapClicked()
        dismissInfoWindows()
        return false
    }

    /// The trail takes the tap from the map, which would close an open info window first.
    func handleHikingTrailTap(routesJson: String) {
        let mapUiState = uiState.mapUiState
        let hasInfoWindow = !mapUiState.distanceInfoWindows.isEmpty || mapUiState.okt?.infoWindow != nil ||
            mapUiState.landscapes?.selectedDestinationId != nil
        if hasInfoWindow {
            dismissInfoWindows()
        } else {
            onHikingTrailClicked(routesJson)
        }
    }

    func dismissInfoWindows() {
        if !uiState.mapUiState.distanceInfoWindows.isEmpty {
            onDistanceInfoWindowDismissed()
        }
        if uiState.mapUiState.okt?.infoWindow != nil {
            onOktInfoWindowDismissed()
        }
        if uiState.mapUiState.landscapes?.selectedDestinationId != nil {
            onLandscapesEvent(LandscapesUiEventsLandscapesInfoWindowDismissed.shared)
        }
    }
}
