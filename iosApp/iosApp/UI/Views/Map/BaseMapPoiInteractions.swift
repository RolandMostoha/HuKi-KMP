@preconcurrency @_spi(Experimental) import MapboxMaps
import Shared
import SwiftUI

/// Taps on the base map style's own point of interest labels; raster base maps have none.
struct BaseMapPoiInteractions: MapContent {
    let baseLayer: Shared.BaseLayer
    let onPoiTapped: (MapPoi?) -> Bool

    var body: some MapContent {
        if baseLayer == .outdoors {
            ForEvery(MapConstants.shared.OUTDOORS_POI_LAYER_IDS, id: \.self) { layerId in
                TapInteraction(.layer(layerId)) { feature, _ in
                    onPoiTapped(MapPoi.from(properties: feature.properties, geometry: feature.geometry))
                }
            }
        } else if baseLayer == .city || baseLayer == .satellite {
            TapInteraction(.standardPoi) { poi, _ in
                onPoiTapped(MapPoi.from(properties: poi.properties, geometry: poi.geometry))
            }
        }
    }
}
