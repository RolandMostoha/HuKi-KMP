package hu.mostoha.mobile.kmp.huki.model.domain

import dev.icerock.moko.resources.ImageResource
import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.huki.shared.SharedRes

enum class BaseLayer(
    val title: StringResource,
    val image: ImageResource,
    val provider: String,
    val hasDarkVariant: Boolean,
    val rasterBaseMap: RasterBaseMap? = null,
    val mapboxStyleUri: String? = null,
) {
    OUTDOORS(
        title = SharedRes.strings.layers_base_outdoors_title,
        image = SharedRes.images.ic_layers_outdoors,
        provider = "Mapbox",
        hasDarkVariant = true,
        mapboxStyleUri = "mapbox://styles/mapbox/outdoors-v12",
    ),
    CITY(
        title = SharedRes.strings.layers_base_city_title,
        image = SharedRes.images.ic_layers_streets,
        provider = "Mapbox",
        hasDarkVariant = true,
        mapboxStyleUri = "mapbox://styles/mapbox/standard",
    ),
    SATELLITE(
        title = SharedRes.strings.layers_base_satellite_title,
        image = SharedRes.images.ic_layers_satellite,
        provider = "Mapbox",
        hasDarkVariant = true,
        mapboxStyleUri = "mapbox://styles/mapbox/standard-satellite",
    ),
    TUHU(
        title = SharedRes.strings.layers_base_tuhu_title,
        image = SharedRes.images.ic_layers_tuhu,
        provider = "turistautak.hu",
        hasDarkVariant = false,
        rasterBaseMap = RasterBaseMap.TUHU,
    ),
    MAPNIK(
        title = SharedRes.strings.layers_base_mapnik_title,
        image = SharedRes.images.ic_layers_mapnik,
        provider = "openstreetmap.org",
        hasDarkVariant = false,
        rasterBaseMap = RasterBaseMap.MAPNIK,
    ),
    OPEN_TOPO(
        title = SharedRes.strings.layers_base_open_topo_title,
        image = SharedRes.images.ic_layers_opentopo,
        provider = "opentopomap.org",
        hasDarkVariant = false,
        rasterBaseMap = RasterBaseMap.OPEN_TOPO,
    ),
    ;

    /**
     * Whether the map renders dark, a light-only layer stays light in dark mode.
     */
    fun isDarkMap(isDarkMode: Boolean): Boolean = isDarkMode && hasDarkVariant

    val offlinePolicy: OfflinePolicy
        get() = rasterBaseMap?.offlinePolicy ?: OfflinePolicy.MAPBOX_TILESTORE
}
