package hu.mostoha.mobile.kmp.huki.features.offlinedownload

import dev.icerock.moko.resources.ImageResource
import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineCountUnit
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineRasterLayer

/**
 * The layers on the map now, the downloadable ones selected: the base layer first, then the visible overlays. A base
 * layer that forbids offline use is listed as online only.
 */
fun offlineLayerOptions(baseLayer: BaseLayer, visibleOverlays: List<OverlayLayer>): List<OfflineLayerOption> {
    val base = baseLayer.toOfflineLayer()?.let { layer ->
        OfflineLayerOption(
            id = layer.id,
            title = baseLayer.title,
            image = baseLayer.image,
            kind = OfflineLayerKind.BASE_MAP,
            isSelected = true,
            isRaster = layer is OfflineLayer.Raster,
        )
    } ?: OfflineLayerOption(
        id = "$ONLINE_ONLY_ID_PREFIX${baseLayer.name}",
        title = baseLayer.title,
        image = baseLayer.image,
        kind = OfflineLayerKind.BASE_MAP,
        isSelected = false,
        isOnlineOnly = true,
    )
    val overlays = visibleOverlays.mapNotNull { overlay ->
        overlay.toOfflineLayer()?.let { layer ->
            OfflineLayerOption(
                id = layer.id,
                title = overlay.title,
                image = overlay.image,
                kind = OfflineLayerKind.OVERLAY,
                isSelected = true,
                isRaster = layer is OfflineLayer.Raster,
            )
        }
    }
    return listOf(base) + overlays
}

private const val ONLINE_ONLY_ID_PREFIX = "online_only_"

/**
 * The downloadable layer behind every option id.
 */
fun offlineLayersById(): Map<String, OfflineLayerInfo> {
    val baseLayers = BaseLayer.entries.mapNotNull { base ->
        base.toOfflineLayer()?.let { OfflineLayerInfo(it, base.title, base.image) }
    }
    val overlays = OverlayLayer.entries.mapNotNull { overlay ->
        overlay.toOfflineLayer()?.let { OfflineLayerInfo(it, overlay.title, overlay.image) }
    }
    return (baseLayers + overlays).associateBy { it.layer.id }
}

data class OfflineLayerInfo(
    val layer: OfflineLayer,
    val title: StringResource,
    val image: ImageResource,
) {
    val unit: OfflineCountUnit
        get() = when (layer) {
            is OfflineLayer.Mapbox -> OfflineCountUnit.PACKS
            is OfflineLayer.Raster -> OfflineCountUnit.TILES
        }
}

private fun BaseLayer.toOfflineLayer(): OfflineLayer? {
    if (!offlinePolicy.isDownloadable) return null
    val rasterBaseMap = rasterBaseMap ?: return OfflineLayer.MapboxStyle(this)
    return OfflineLayer.Raster(rasterBaseMap.toOfflineRasterLayer())
}

private val OverlayLayer.title: StringResource
    get() = when (this) {
        OverlayLayer.TURISTAUTAK -> SharedRes.strings.layers_overlay_hiking_title
        OverlayLayer.FREEMAP_HIKING -> SharedRes.strings.layers_overlay_freemap_title
        OverlayLayer.WAYMARKED_CYCLING -> SharedRes.strings.layers_overlay_bike_title
    }

private val OverlayLayer.image: ImageResource
    get() = when (this) {
        OverlayLayer.TURISTAUTAK -> SharedRes.images.ic_layers_hiking
        OverlayLayer.FREEMAP_HIKING -> SharedRes.images.ic_layers_freemap
        OverlayLayer.WAYMARKED_CYCLING -> SharedRes.images.ic_layers_bike
    }
