package hu.mostoha.mobile.kmp.huki.model.mapper

import hu.mostoha.mobile.kmp.huki.model.db.OfflineAreaEntity
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import org.maplibre.spatialk.units.extensions.inMeters
import org.maplibre.spatialk.units.extensions.meters
import kotlin.time.Instant

private const val LAYER_ID_SEPARATOR = ","

fun OfflineArea.toOfflineAreaEntity(): OfflineAreaEntity =
    OfflineAreaEntity(
        id = id,
        kind = kind.name,
        sourceReference = sourceReference,
        name = name,
        corridorRadiusMeters = corridorRadius.inMeters,
        layerIds = layers.joinToString(LAYER_ID_SEPARATOR) { it.id },
        status = status.name,
        createdAt = createdAt.toEpochMilliseconds(),
        downloadedAt = downloadedAt?.toEpochMilliseconds(),
    )

/**
 * Layers HuKi no longer offers are left out. Null for an unknown kind.
 */
fun OfflineAreaEntity.toOfflineArea(rasterLayers: List<OfflineRasterLayer>): OfflineArea? {
    val kind = OfflineAreaKind.entries.firstOrNull { it.name == kind } ?: return null
    return OfflineArea(
        id = id,
        kind = kind,
        sourceReference = sourceReference,
        name = name,
        corridorRadius = corridorRadiusMeters.meters,
        layers = layerIds.split(LAYER_ID_SEPARATOR).mapNotNull { it.toOfflineLayer(rasterLayers) },
        status = OfflineAreaStatus.entries.firstOrNull { it.name == status } ?: OfflineAreaStatus.INCOMPLETE,
        createdAt = Instant.fromEpochMilliseconds(createdAt),
        downloadedAt = downloadedAt?.let(Instant::fromEpochMilliseconds),
    )
}

private fun String.toOfflineLayer(rasterLayers: List<OfflineRasterLayer>): OfflineLayer? =
    when {
        startsWith(OfflineLayer.MAPBOX_ID_PREFIX) -> {
            val name = removePrefix(OfflineLayer.MAPBOX_ID_PREFIX)
            BaseLayer.entries.firstOrNull {
                it.name == name && it.mapboxStyleUri != null
            }?.let { OfflineLayer.MapboxStyle(it) }
        }
        startsWith(OfflineLayer.TILESET_ID_PREFIX) -> {
            val layerId = removePrefix(OfflineLayer.TILESET_ID_PREFIX)
            OverlayLayer.entries.firstOrNull {
                it.layerId == layerId && it.offlineStyleUri != null
            }?.let { OfflineLayer.MapboxTileset(it) }
        }
        startsWith(OfflineLayer.RASTER_ID_PREFIX) -> {
            val layerKey = removePrefix(OfflineLayer.RASTER_ID_PREFIX)
            rasterLayers.firstOrNull { it.layerKey == layerKey }?.let { OfflineLayer.Raster(it) }
        }
        else -> null
    }
