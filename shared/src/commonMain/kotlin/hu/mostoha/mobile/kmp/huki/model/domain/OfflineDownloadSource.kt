package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * What an offline download covers.
 */
sealed interface OfflineDownloadSource {
    val name: String?

    /**
     * The corridor around a GPX track.
     */
    data class Gpx(
        val fileUri: String,
        override val name: String,
        val path: List<Location>,
    ) : OfflineDownloadSource

    /**
     * A hand-drawn area, without a [name] until it is named after where it ends up.
     */
    data class Manual(
        override val name: String?,
        val bounds: OfflineAreaBounds,
    ) : OfflineDownloadSource
}
