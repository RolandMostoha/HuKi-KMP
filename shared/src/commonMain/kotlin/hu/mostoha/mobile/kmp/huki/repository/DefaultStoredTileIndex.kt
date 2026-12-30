package hu.mostoha.mobile.kmp.huki.repository

import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.util.OFFLINE_RASTER_MAX_ZOOM
import hu.mostoha.mobile.kmp.huki.util.OfflineTileUrlMatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Reloads from the store when it changes, at most once per [reloadInterval]: a download saves thousands of tiles.
 */
class DefaultStoredTileIndex(
    private val store: OfflineTileStore,
    private val urlMatcher: OfflineTileUrlMatcher,
    scope: CoroutineScope,
    private val reloadInterval: Duration = RELOAD_INTERVAL,
) : StoredTileIndex {
    private val storedTiles = MutableStateFlow<Map<String, Set<Long>>>(emptyMap())
    private val _tileUrlTemplates = MutableStateFlow<Map<String, String>>(emptyMap())
    override val tileUrlTemplates: StateFlow<Map<String, String>> = _tileUrlTemplates.asStateFlow()

    init {
        scope.launch {
            store.changes
                .onStart { emit(Unit) }
                .conflate()
                .collect {
                    reload()
                    delay(reloadInterval)
                }
        }
    }

    override fun isStoredTileUrl(url: String): Boolean =
        runCatching {
            val (layerKey, tile) = urlMatcher.match(url) ?: return false
            // Beyond the download's max zoom the stored source draws its tile enlarged: the network one would double it
            val depth = tile.z - OFFLINE_RASTER_MAX_ZOOM
            val storedTile = if (depth > 0) tile.parent(depth) else tile
            storedTiles.value[layerKey]?.contains(storedTile.packed()) == true
        }.onFailure { Logger.e(it) { "Offline: failed to look up a stored tile." } }
            .getOrDefault(false)

    private suspend fun reload() {
        val tiles = store.storedTiles()
        storedTiles.value = tiles.groupBy({ it.layerKey }, { it.tile.packed() }).mapValues { it.value.toHashSet() }
        _tileUrlTemplates.value = tiles.map { it.layerKey }.distinct().associateWith { store.tileUrlTemplate(it) }
    }

    /**
     * Zoom fits 5 bits and x / y 29 bits each: enough up to zoom 29.
     */
    private fun MapTile.packed(): Long = (z.toLong() shl ZOOM_SHIFT) or (x.toLong() shl X_SHIFT) or y.toLong()

    private companion object {
        val RELOAD_INTERVAL = 2.seconds
        const val ZOOM_SHIFT = 58
        const val X_SHIFT = 29
    }
}
