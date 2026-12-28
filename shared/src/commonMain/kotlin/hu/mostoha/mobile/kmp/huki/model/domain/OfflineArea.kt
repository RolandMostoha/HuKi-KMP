package hu.mostoha.mobile.kmp.huki.model.domain

import org.maplibre.spatialk.units.Length
import org.maplibre.spatialk.units.extensions.kilometers
import kotlin.time.Instant

/**
 * An area downloaded for offline use: the tiles of [layers] within [corridorRadius] of a path.
 */
data class OfflineArea(
    val id: String,
    val kind: OfflineAreaKind,
    /**
     * What the area was made from, e.g. the GPX file's URI for [OfflineAreaKind.GPX].
     */
    val sourceReference: String,
    val name: String,
    val corridorRadius: Length,
    val layers: List<OfflineLayer>,
    val status: OfflineAreaStatus,
    val createdAt: Instant,
    /**
     * When a download or refresh last finished fully, null before the first one.
     */
    val downloadedAt: Instant? = null,
) {
    companion object {
        val GPX_CORRIDOR_RADIUS = 1.5.kilometers
    }
}

enum class OfflineAreaKind {
    GPX,

    /**
     * Hand-drawn on the map: its [OfflineArea.sourceReference] holds the bounds.
     */
    MANUAL,
}

enum class OfflineAreaStatus {
    DOWNLOADING,

    /**
     * Stopped or some tiles failed: downloading again fetches only what is missing.
     */
    INCOMPLETE,
    COMPLETE,
}
