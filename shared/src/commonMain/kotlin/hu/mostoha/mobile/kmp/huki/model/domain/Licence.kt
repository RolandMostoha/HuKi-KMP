package hu.mostoha.mobile.kmp.huki.model.domain

import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.huki.shared.SharedRes

/**
 * Every map, data source and service HuKi credits, kept in sync with the README "Licence resources" list by a test.
 */
enum class Licence(
    val title: String,
    val usage: StringResource,
    val url: String,
) {
    MAPBOX(
        title = "Mapbox",
        usage = SharedRes.strings.licence_usage_mapbox,
        url = "https://www.mapbox.com/",
    ),
    OPENSTREETMAP(
        title = "OpenStreetMap",
        usage = SharedRes.strings.licence_usage_openstreetmap,
        url = "https://www.openstreetmap.org/copyright",
    ),
    HIKING_TRAILS(
        title = "Turistautak (openstreetmap.hu)",
        usage = SharedRes.strings.licence_usage_hiking_trails,
        url = "https://turistautak.openstreetmap.hu/",
    ),
    FREEMAP(
        title = "Freemap Slovakia",
        usage = SharedRes.strings.licence_usage_freemap,
        url = "https://www.freemap.sk/",
    ),
    WAYMARKED_TRAILS(
        title = "Waymarked Trails",
        usage = SharedRes.strings.licence_usage_waymarked_trails,
        url = "https://waymarkedtrails.org/",
    ),
    TUHU(
        title = "TuHu (turistautak.hu)",
        usage = SharedRes.strings.licence_usage_tuhu,
        url = "https://turistautak.hu/",
    ),
    MAPNIK(
        title = "OpenStreetMap Mapnik",
        usage = SharedRes.strings.licence_usage_mapnik,
        url = "https://operations.osmfoundation.org/policies/tiles/",
    ),
    OPEN_TOPO_MAP(
        title = "OpenTopoMap",
        usage = SharedRes.strings.licence_usage_open_topo_map,
        url = "https://opentopomap.org/about",
    ),
    KEKTURA(
        title = "Kéktúra (kektura.hu)",
        usage = SharedRes.strings.licence_usage_kektura,
        url = "https://www.kektura.hu/",
    ),
    AKTIV_KALANDOR(
        title = "Aktív Kalandor",
        usage = SharedRes.strings.licence_usage_hike_collection,
        url = "https://aktivkalandor.hu/",
    ),
    KIRANDULASTIPPEK(
        title = "Kirándulástippek",
        usage = SharedRes.strings.licence_usage_hike_collection,
        url = "https://kirandulastippek.hu/",
    ),
    TERMESZETJARO(
        title = "Természetjáró",
        usage = SharedRes.strings.licence_usage_hike_collection,
        url = "https://www.termeszetjaro.hu/",
    ),
    LOCATION_IQ(
        title = "LocationIQ",
        usage = SharedRes.strings.licence_usage_location_iq,
        url = "https://locationiq.com/",
    ),
    GRAPHHOPPER(
        title = "GraphHopper",
        usage = SharedRes.strings.licence_usage_graphhopper,
        url = "https://www.graphhopper.com/",
    ),
    ;

    val displayUrl: String
        get() = url.removePrefix("https://").removePrefix("www.").removeSuffix("/")
}
