package hu.mostoha.mobile.kmp.huki.ui.features.map

import kotlinx.coroutines.channels.Channel

/**
 * Lets a layer on top of the map zoom it out every frame, without a camera effect per frame.
 */
class MapZoomOutRequests {
    private val requests = Channel<Double>(Channel.UNLIMITED)

    fun zoomOut(levels: Double) {
        requests.trySend(levels)
    }

    suspend fun collect(onZoomOut: (Double) -> Unit) {
        for (levels in requests) onZoomOut(levels)
    }
}
