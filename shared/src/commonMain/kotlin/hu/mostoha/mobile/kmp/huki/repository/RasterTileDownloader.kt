package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.model.domain.RasterDownloadProgress
import kotlinx.coroutines.flow.Flow

interface RasterTileDownloader {
    /**
     * Adds [tiles] to the area and downloads the area's tiles of [layer] that are not stored yet, so a cancelled
     * download resumes where it stopped: without [tiles], with the tiles added before. Fails with a
     * [RasterDownloadStoppedException] when the tile server asks to slow down or refuses the download.
     * [refresh] fetches every tile of the area again, asking with the stored ETag: an unchanged tile keeps its file.
     */
    fun download(
        areaId: String,
        layer: OfflineRasterLayer,
        tiles: Collection<MapTile>?,
        refresh: Boolean = false,
    ): Flow<RasterDownloadProgress>
}

/**
 * The tile server must not get any more requests: every further one risks a block of HuKi's User-Agent for all users.
 */
sealed class RasterDownloadStoppedException(message: String) : Exception(message)

class RasterDownloadRateLimitedException(url: String) : RasterDownloadStoppedException("Tile server rate limit: $url")

class RasterDownloadRefusedException(url: String) : RasterDownloadStoppedException("Tile server refused: $url")
