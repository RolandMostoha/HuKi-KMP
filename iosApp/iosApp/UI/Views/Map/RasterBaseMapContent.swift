@preconcurrency import MapboxMaps
import Shared
import SwiftUI

struct RasterBaseMapContent: MapContent {
    let rasterBaseMap: RasterBaseMap
    let tileScale: MapTileScale
    let offlineTileUrl: String?

    var body: some MapContent {
        let tileSize = rasterBaseMap.tileSize(tileScale: tileScale)
        let sourceId = rasterBaseMap.layerId(tileSize: tileSize)
        source(id: sourceId, tileSize: tileSize, tiles: rasterBaseMap.tiles, maxZoom: rasterBaseMap.maxZoom)
        RasterLayer(id: sourceId, source: sourceId)
            .rasterEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
        if let offlineTileUrl {
            let offlineSourceId = "\(sourceId)-offline"
            source(
                id: offlineSourceId,
                tileSize: tileSize,
                tiles: [offlineTileUrl],
                maxZoom: offlineRasterMaxZoom(maxZoom: rasterBaseMap.maxZoom)
            )
            .maxOverscaleFactorForParentTiles(Double(OfflineLayersKt.OFFLINE_MAX_OVERSCALE_FACTOR_FOR_PARENT_TILES))
            RasterLayer(id: offlineSourceId, source: offlineSourceId)
                .rasterEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
        }
    }

    private func source(id: String, tileSize: Int64, tiles: [String], maxZoom: Int64) -> RasterSource {
        var source = RasterSource(id: id)
            .tiles(tiles)
            .tileSize(Double(tileSize))
            .minzoom(Double(rasterBaseMap.minZoom))
            .maxzoom(Double(maxZoom))
        // RasterSource has no attribution modifier
        source.attribution = rasterBaseMap.attribution
        return source
    }
}
