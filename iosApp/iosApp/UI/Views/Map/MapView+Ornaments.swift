import Shared
import SwiftUI

extension MapView {
    @ViewBuilder
    var debugZoomLevelOrnament: some View {
        if FeatureFlags.shared.DEBUG_ZOOM_LEVEL_ENABLED {
            MapDebugZoomLevelView(zoom: cameraZoom, baseLayer: uiState.mapUiState.baseLayer)
                .padding(.top, 62)
                .padding(.leading, 16)
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
                .allowsHitTesting(false)
        }
    }

    var altitudeOrnament: some View {
        ZStack {
            if let altitude = uiState.myLocationState.altitude {
                MapAltitudeView(altitude: altitude.int32Value, baseLayer: uiState.mapUiState.baseLayer)
                    .transition(.opacity)
            }
        }
        .padding(.top, 42)
        .padding(.leading, 16)
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .allowsHitTesting(false)
        .animation(.stateChange, value: uiState.myLocationState.altitude == nil)
    }

    // Landscape moves the compass off the zoom buttons, below the scale bar and the altitude
    private static let landscapeCompassTopPadding: CGFloat = 64

    @ViewBuilder
    var compassOrnament: some View {
        if isCompassVisible {
            let topPadding = isMapLandscape
                ? Self.landscapeCompassTopPadding
                : CGFloat(SharedDimens.shared.MAP_COMPASS_TOP_PADDING)
            CompassOrnamentView(
                bearing: cameraBearing,
                accessibilityLabel: strings.get(id: SharedRes.strings().my_location_a11y_compass),
                onTap: onCompassClicked
            )
            .padding(.top, topPadding)
            .padding(isMapLandscape ? .leading : .trailing, 16)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: isMapLandscape ? .topLeading : .topTrailing)
            .transition(.opacity)
        }
    }

    func isFacingNorth(_ bearing: Double) -> Bool {
        let tolerance = MapConstants.shared.MAP_FACING_NORTH_TOLERANCE
        let rotation = abs(bearing)
        return rotation >= 360.0 - tolerance || rotation <= tolerance
    }
}
