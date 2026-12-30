package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxPackLevel
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer

/**
 * Read from Mapbox's tile store after downloading a hilly, a flat, a town and a Budapest square (2026-12-28). Zoom 11
 * and 12 sizes lean high for the countryside, but a big city's packs are several times larger. Check them on every
 * Mapbox update.
 */
fun mapboxPackLevels(layer: OfflineLayer.Mapbox): List<MapboxPackLevel> =
    when (layer) {
        is OfflineLayer.MapboxTileset -> HIKING_PACK_LEVELS
        is OfflineLayer.MapboxStyle -> when (layer.baseLayer) {
            BaseLayer.CITY -> STANDARD_PACK_LEVELS
            BaseLayer.SATELLITE -> SATELLITE_PACK_LEVELS
            else -> OUTDOORS_PACK_LEVELS
        }
    }

private val OUTDOORS_PACK_LEVELS = listOf(
    MapboxPackLevel(zoom = 0, packsPerTile = 3, averagePackBytes = 11_190_000),
    MapboxPackLevel(zoom = 6, packsPerTile = 3, averagePackBytes = 8_690_000),
    MapboxPackLevel(zoom = 11, packsPerTile = 2, averagePackBytes = 500_000),
    MapboxPackLevel(zoom = 12, packsPerTile = 2, averagePackBytes = 330_000),
)

private val STANDARD_PACK_LEVELS = listOf(
    MapboxPackLevel(zoom = 0, packsPerTile = 4, averagePackBytes = 15_380_000),
    MapboxPackLevel(zoom = 6, packsPerTile = 5, averagePackBytes = 5_110_000),
    MapboxPackLevel(zoom = 10, packsPerTile = 1, averagePackBytes = 2_330_000),
    MapboxPackLevel(zoom = 11, packsPerTile = 8, averagePackBytes = 910_000),
    MapboxPackLevel(zoom = 12, packsPerTile = 6, averagePackBytes = 150_000),
)

private val SATELLITE_PACK_LEVELS = listOf(
    MapboxPackLevel(zoom = 0, packsPerTile = 4, averagePackBytes = 19_400_000),
    MapboxPackLevel(zoom = 6, packsPerTile = 4, averagePackBytes = 10_420_000),
    MapboxPackLevel(zoom = 10, packsPerTile = 1, averagePackBytes = 2_330_000),
    MapboxPackLevel(zoom = 11, packsPerTile = 3, averagePackBytes = 3_900_000),
    MapboxPackLevel(zoom = 12, packsPerTile = 2, averagePackBytes = 7_300_000),
)

private val HIKING_PACK_LEVELS = listOf(
    MapboxPackLevel(zoom = 0, packsPerTile = 1, averagePackBytes = 22_000),
    MapboxPackLevel(zoom = 6, packsPerTile = 1, averagePackBytes = 830_000),
    MapboxPackLevel(zoom = 11, packsPerTile = 1, averagePackBytes = 200_000),
)
