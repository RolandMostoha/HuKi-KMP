@preconcurrency import MapboxMaps
import Shared
import SwiftUI

struct OverlaysMapContent: MapContent {
    let baseLayer: Shared.BaseLayer
    let overlays: [OverlayLayer]
    let tileScale: MapTileScale
    let isDarkMode: Bool
    let hikingLayerSettings: HikingLayerSettings
    var highlightedTrailRouteIds: [Int64] = []
    var onHikingTrailClicked: (String) -> Void = { _ in }

    private let outdoorsSlotId = "overlays-slot"

    private var scaledOverlays: [ScaledOverlay] {
        overlays.map { ScaledOverlay(overlay: $0, tileScale: tileScale) }
    }

    var body: some MapContent {
        let scaledOverlays = scaledOverlays
        ForEvery(scaledOverlays) { scaled in
            if let raster = scaled.overlay.raster {
                source(scaled, raster: raster)
            } else {
                HikingVectorMapContent.source()
            }
        }
        if baseLayer == .outdoors && !overlays.isEmpty {
            // Classic styles have no slots, and only a slot layer can be placed at a custom position.
            SlotLayer(id: outdoorsSlotId)
                .position(.below(MapConstants.shared.OUTDOORS_HIKING_LAYER_BELOW_ID))
        }
        // Own ids per slot and raster base map, so switching re-adds the layers above the new base layer. The overlay
        // list is in the ids too: a layer added later lands at the anchor, not after its siblings, so all are re-added
        let order = scaledOverlays.map(\.id).joined(separator: "+")
        ForEvery(scaledOverlays) { scaled in
            switch baseLayer {
            case .outdoors:
                overlayLayer(scaled, id: "\(scaled.id)-outdoors-\(order)", slot: Slot(stringLiteral: outdoorsSlotId))
            case .tuhu, .mapnik, .openTopo:
                overlayLayer(scaled, id: "\(scaled.id)-\(baseLayer.rasterBaseMap?.id ?? "raster")-\(order)", slot: nil)
            default:
                overlayLayer(scaled, id: "\(scaled.id)-middle-\(order)", slot: .middle)
            }
        }
    }

    private func source(_ scaled: ScaledOverlay, raster: RasterOverlay) -> RasterSource {
        var source = RasterSource(id: scaled.id)
            .tiles(raster.scaledTiles(tileScale: scaled.tileScale))
            .tileSize(Double(raster.scaledTileSize(tileScale: scaled.tileScale)))
            .minzoom(Double(raster.minZoom))
            .maxzoom(Double(raster.maxZoom))
            .prefetchZoomDelta(Double(raster.prefetchZoomDelta))
            .maxOverscaleFactorForParentTiles(Double(raster.maxOverscaleFactorForParentTiles))
        // RasterSource has no attribution modifier
        source.attribution = raster.attribution
        return source
    }

    @MapContentBuilder
    private func overlayLayer(_ scaled: ScaledOverlay, id: String, slot: Slot?) -> some MapContent {
        if scaled.overlay.raster == nil {
            HikingVectorMapContent(idSuffix: "-" + id, slot: slot, isDarkOutdoors: isDarkMode && baseLayer == .outdoors,
                                   isDarkMap: isDarkMode && baseLayer.rasterBaseMap == nil,
                                   settings: hikingLayerSettings,
                                   highlightedRouteIds: highlightedTrailRouteIds,
                                   onTrailClicked: onHikingTrailClicked)
        } else {
            rasterLayer(scaled, id: id)
                .slot(slot)
        }
    }

    private func rasterLayer(_ scaled: ScaledOverlay, id: String) -> RasterLayer {
        RasterLayer(id: id, source: scaled.id)
            .rasterEmissiveStrength(MapLighting.shared.OVERLAY_EMISSIVE_STRENGTH)
    }
}

// A source's tile size can't change, so the tile size is part of its id
private struct ScaledOverlay: Identifiable {
    let overlay: OverlayLayer
    let tileScale: MapTileScale

    var id: String { overlay.sourceId(tileScale: tileScale) }
}
