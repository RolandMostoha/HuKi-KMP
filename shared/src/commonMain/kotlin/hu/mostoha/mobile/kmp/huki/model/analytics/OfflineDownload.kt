package hu.mostoha.mobile.kmp.huki.model.analytics

enum class OfflineDownloadOrigin(val value: String) {
    GPX("gpx"),
    AREA("area"),
    REFRESH("refresh"),
}

enum class OfflineDownloadOutcome(val value: String) {
    COMPLETE("complete"),
    INCOMPLETE("incomplete"),
    CANCELLED("cancelled"),
}

/**
 * A layer's tile server, short enough for a GA4 event name (40 characters).
 */
enum class OfflineAnalyticsLayer(val value: String) {
    MAPBOX("mapbox"),
    HIKING("hiking"),
    FREEMAP("freemap"),
    CYCLING("cycling"),
    TUHU("tuhu"),
    OPENTOPO("opentopo"),
    OTHER("other"),
}

enum class OfflineLayerOutcome(val value: String) {
    COMPLETE("complete"),
    INCOMPLETE("incomplete"),
    RATE_LIMITED("rate_limited"),
    REFUSED("refused"),
    MAPBOX_LIMIT("mapbox_limit"),
    NO_CONNECTION("no_connection"),
    DISK_FULL("disk_full"),
    ERROR("error"),
}

enum class OfflineLimitHit(val value: String) {
    TILES_GPX("tiles_gpx"),
    TILES_AREA("tiles_area"),
    PACKS("packs"),
    STORAGE("storage"),
    AREA_TOO_LARGE("area_too_large"),
    TRACK_AREA_TOO_LARGE("track_area_too_large"),
}
