package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * Progress of every layer of an area, by `OfflineLayer.id`.
 */
data class OfflineDownloadProgress(
    val layers: Map<String, OfflineLayerProgress>,
    /**
     * Paused by the user: it continues only when resumed, not when the app is back online or in the foreground.
     */
    val isPaused: Boolean = false,
) {
    /**
     * The average of the layers' fractions: Mapbox counts resources, raster layers count tiles.
     */
    val fraction: Float
        get() = if (layers.isEmpty()) 0f else layers.values.map { it.fraction }.average().toFloat()

    val isFinished: Boolean
        get() = layers.values.all { it.isFinished }

    val isComplete: Boolean
        get() = layers.values.all { it.isComplete }

    val downloadedBytes: Long
        get() = layers.values.sumOf { it.downloadedBytes }
}

data class OfflineLayerProgress(
    val completed: Long = 0,
    val total: Long = 0,
    val failed: Long = 0,
    val downloadedBytes: Long = 0,
    val isFinished: Boolean = false,
    val error: OfflineDownloadError? = null,
) {
    val fraction: Float
        get() = when {
            isFinished && error == null -> 1f
            total == 0L -> 0f
            else -> completed.toFloat() / total
        }

    val isComplete: Boolean
        get() = isFinished && failed == 0L && error == null
}

enum class OfflineDownloadError {
    /**
     * A community tile server asked to slow down.
     */
    RATE_LIMITED,

    /**
     * A community tile server refused the download (403), e.g. it took it for a policy-breaking bulk download.
     */
    REFUSED,

    /**
     * The 750 Mapbox tile packs per device are used up.
     */
    MAPBOX_TILE_COUNT_EXCEEDED,

    /**
     * The device went offline: the download stopped and starts again once it is back online.
     */
    NO_CONNECTION,
    DISK_FULL,
    OTHER,
}
