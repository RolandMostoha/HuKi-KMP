package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.model.domain.RasterDownloadProgress
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class FakeRasterTileDownloader(
    private val progress: (OfflineRasterLayer) -> List<RasterDownloadProgress> = { listOf(DONE) },
    private val failure: (OfflineRasterLayer) -> Exception? = { null },
    private val finishGate: CompletableDeferred<Unit>? = null,
) : RasterTileDownloader {
    val downloads = mutableListOf<Pair<String, Collection<MapTile>?>>()
    val refreshes = mutableListOf<Boolean>()

    override fun download(
        areaId: String,
        layer: OfflineRasterLayer,
        tiles: Collection<MapTile>?,
        refresh: Boolean,
    ): Flow<RasterDownloadProgress> =
        flow {
            downloads += layer.layerKey to tiles
            refreshes += refresh
            progress(layer).forEach { emit(it) }
            finishGate?.await()
            failure(layer)?.let { throw it }
        }

    companion object {
        val DONE = RasterDownloadProgress(total = 10, stored = 10, failed = 0, downloadedBytes = 1000)
    }
}
