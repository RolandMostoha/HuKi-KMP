import Shared

extension MapView {
    func handleMapTap() -> Bool {
        onMapClicked()
        dismissInfoWindows()
        return false
    }

    /// The trail takes the tap from the map, which would close an open info window first.
    func handleHikingTrailTap(routesJson: String) {
        if hasInfoWindow {
            dismissInfoWindows()
        } else {
            onHikingTrailClicked(routesJson)
        }
    }

    /// The label takes the tap from the map, which would close an open info window first.
    func handlePoiTap(_ poi: MapPoi?) -> Bool {
        guard let poi else { return false }
        if hasInfoWindow {
            dismissInfoWindows()
        } else {
            onMapPoiClicked(poi)
        }
        return true
    }

    private var hasInfoWindow: Bool {
        let mapUiState = uiState.mapUiState
        return !mapUiState.distanceInfoWindows.isEmpty || mapUiState.okt?.infoWindow != nil ||
            mapUiState.landscapes?.selectedDestinationId != nil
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
