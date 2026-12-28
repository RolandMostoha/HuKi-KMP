package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * Whether and how a map layer can be downloaded for offline use.
 */
enum class OfflinePolicy {
    /**
     * Mapbox-hosted, downloaded as a Mapbox tile region.
     */
    MAPBOX_TILESTORE,

    /**
     * Raster tiles downloaded and stored by HuKi.
     */
    ALLOWED,

    /**
     * The tile server's usage policy forbids bulk or offline download: online only.
     */
    PROHIBITED,
    ;

    val isDownloadable: Boolean
        get() = this != PROHIBITED
}
