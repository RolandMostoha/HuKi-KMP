package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * A layer an offline area can download.
 */
sealed interface OfflineLayer {
    val id: String

    /**
     * Downloaded into Mapbox's TileStore.
     */
    sealed interface Mapbox : OfflineLayer

    /**
     * A base map with its style. The styles of an area share one tile region.
     */
    data class MapboxStyle(val baseLayer: BaseLayer) : Mapbox {
        override val id: String = MAPBOX_ID_PREFIX + baseLayer.name
    }

    /**
     * An overlay's own vector tileset, in its own tile region: its progress and size stay apart from the base map's.
     */
    data class MapboxTileset(val overlay: OverlayLayer) : Mapbox {
        override val id: String = TILESET_ID_PREFIX + overlay.layerId

        fun regionId(areaId: String): String = "$areaId:${overlay.layerId}"
    }

    /**
     * Downloaded tile by tile into the offline tile store.
     */
    data class Raster(val layer: OfflineRasterLayer) : OfflineLayer {
        override val id: String = RASTER_ID_PREFIX + layer.layerKey
    }

    companion object {
        const val MAPBOX_ID_PREFIX = "mapbox:"
        const val TILESET_ID_PREFIX = "tileset:"
        const val RASTER_ID_PREFIX = "raster:"
    }
}
