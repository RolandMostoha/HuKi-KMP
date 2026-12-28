@preconcurrency import MapboxMaps

/// Lets a view on top of the map zoom it out every frame, without a camera effect per frame.
@MainActor
final class MapZoomOutController {
    weak var map: MapboxMap?

    func zoomOut(by levels: Double) {
        guard let map else { return }
        map.setCamera(to: CameraOptions(zoom: map.cameraState.zoom - levels))
    }
}
