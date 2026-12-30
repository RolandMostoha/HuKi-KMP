@preconcurrency @_spi(Experimental) import MapboxMaps
import Shared
import SwiftUI

/// Map content the base layer style doesn't carry itself: the Outdoors dark mode and the raster tiles.
struct BaseLayerMapContent: MapContent {
    let baseLayer: Shared.BaseLayer
    let isDarkMode: Bool
    let tileScale: MapTileScale
    let offlineTileUrl: String?

    var body: some MapContent {
        if isDarkMode && baseLayer == .outdoors {
            ColorTheme(base64: OutdoorsColorTheme.shared.DARK_MAP_LUT_BASE64)
        }
        if let rasterBaseMap = baseLayer.rasterBaseMap {
            RasterBaseMapContent(rasterBaseMap: rasterBaseMap, tileScale: tileScale, offlineTileUrl: offlineTileUrl)
        }
    }
}
