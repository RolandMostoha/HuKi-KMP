@preconcurrency @_spi(Experimental) import MapboxMaps
import Shared
import SwiftUI

/// A sheet's camera fit and the viewport it set, so it can be framed again with new padding.
struct CameraFit {
    let effect: MapUiEffectsUpdateCamera
    let viewport: Viewport
}

extension MapView {
    /// Frames the open sheet's content again when the map's size or the side panel changes, e.g. on a rotation, a
    /// resize or a fold. A pan turns the viewport idle and any other camera move replaces it, which keeps the map
    /// where the user or the app moved it.
    func refitCameraForLayout() {
        guard uiState.sheet != nil, let fit = cameraFit, viewport == fit.viewport else { return }
        updateCamera(fit.effect)
    }
}
