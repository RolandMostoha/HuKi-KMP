package hu.mostoha.mobile.kmp.huki.repository

import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.database.OfflineAreaDao
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxOfflineErrorType
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileRegion
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxTileStoreUsage
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaUsage
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadError
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineStorage
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineArea
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineAreaEntity
import hu.mostoha.mobile.kmp.huki.util.OFFLINE_MIN_ZOOM
import hu.mostoha.mobile.kmp.huki.util.downloadableRasterLayers
import hu.mostoha.mobile.kmp.huki.util.gpxOfflineSourceReference
import hu.mostoha.mobile.kmp.huki.util.offlineTileCover
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Clock
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class DefaultOfflineRepository(
    private val areaDao: OfflineAreaDao,
    private val tileStore: OfflineTileStore,
    private val rasterTileDownloader: RasterTileDownloader,
    private val mapboxOfflineDownloader: MapboxOfflineDownloader,
    private val mapboxTileStoreUsageReader: MapboxTileStoreUsageReader,
    private val clock: Clock,
    private val defaultDispatcher: CoroutineDispatcher,
) : OfflineRepository {
    private val rasterLayers = downloadableRasterLayers()

    private val interruptedReset = Mutex()
    private var isInterruptedReset = false

    override val areas: Flow<List<OfflineArea>> =
        areaDao.observeAll()
            .onStart { resetInterruptedDownloads() }
            .map { entities -> entities.mapNotNull { it.toOfflineArea(rasterLayers) } }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun createArea(
        kind: OfflineAreaKind,
        sourceReference: String,
        name: String,
        layers: List<OfflineLayer>,
    ): OfflineArea {
        val area = OfflineArea(
            id = Uuid.random().toString(),
            kind = kind,
            sourceReference = sourceReference,
            name = name,
            corridorRadius = OfflineArea.GPX_CORRIDOR_RADIUS,
            layers = layers.distinctBy { it.id },
            status = OfflineAreaStatus.INCOMPLETE,
            createdAt = clock.now(),
        )
        areaDao.upsert(area.toOfflineAreaEntity())
        return area
    }

    override fun download(
        areaId: String,
        geometry: OfflineAreaGeometry?,
        refresh: Boolean,
    ): Flow<OfflineDownloadProgress> =
        flow {
            resetInterruptedDownloads()
            val area = requireNotNull(areaDao.getById(areaId)?.toOfflineArea(rasterLayers)) { "Unknown offline area" }
            areaDao.updateStatus(areaId, OfflineAreaStatus.DOWNLOADING.name)
            var progress = OfflineDownloadProgress(area.layers.associate { it.id to OfflineLayerProgress() })
            try {
                emit(progress)
                val cover = geometry?.let {
                    withContext(defaultDispatcher) {
                        offlineTileCover(it, OFFLINE_MIN_ZOOM..coverMaxZoom(area.layers))
                    }
                }
                merge(*layerDownloads(area, cover, refresh).toTypedArray()).collect { (layerIds, layerProgress) ->
                    progress = OfflineDownloadProgress(progress.layers + layerIds.associateWith { layerProgress })
                    emit(progress)
                }
            } finally {
                val keepsComplete = refresh && area.status == OfflineAreaStatus.COMPLETE
                val status = if (progress.isComplete || keepsComplete) {
                    OfflineAreaStatus.COMPLETE
                } else {
                    OfflineAreaStatus.INCOMPLETE
                }
                withContext(NonCancellable) {
                    if (progress.isComplete) {
                        areaDao.updateDownloaded(areaId, status.name, clock.now().toEpochMilliseconds())
                    } else {
                        areaDao.updateStatus(areaId, status.name)
                    }
                }
            }
        }

    override suspend fun storedProgress(areaId: String): OfflineDownloadProgress? {
        val area = areaDao.getById(areaId)?.toOfflineArea(rasterLayers) ?: return null
        val regions = mapboxOfflineDownloader.regions().associateBy { it.id }
        return OfflineDownloadProgress(
            area.layers.associate { layer ->
                layer.id to when (layer) {
                    is OfflineLayer.Raster -> storedRasterProgress(areaId, layer.layer.layerKey)
                    is OfflineLayer.MapboxStyle -> regions[areaId].toStoredProgress()
                    is OfflineLayer.MapboxTileset -> regions[layer.regionId(areaId)].toStoredProgress()
                }
            },
        )
    }

    private suspend fun storedRasterProgress(areaId: String, layerKey: String): OfflineLayerProgress {
        val total = tileStore.areaTileCount(areaId, layerKey)
        return OfflineLayerProgress(
            completed = (total - tileStore.missingTiles(areaId, layerKey).size).toLong(),
            total = total.toLong(),
            downloadedBytes = tileStore.areaLayerSizeBytes(areaId, layerKey),
        )
    }

    override suspend fun storage(): OfflineStorage {
        val regions = mapboxOfflineDownloader.regions()
        val areaIds = areaDao.getAll().map { it.id }
        val mapboxUsage = mapboxTileStoreUsage()
        return OfflineStorage(
            areas = areaIds.associateWith { id ->
                val regionIds = mapboxRegionIds(id)
                val areaRegions = regions.filter { it.id in regionIds }
                OfflineAreaUsage(
                    sizeBytes = tileStore.areaSizeBytes(id) + areaRegions.sumOf { it.completedResourceSize },
                    rasterTiles = tileStore.areaStoredTileCount(id),
                    mapboxTilePacks = areaRegions.sumOf { it.requiredResourceCount },
                )
            },
            usedBytes = mapboxUsage?.let { tileStore.totalSizeBytes() + it.bytes },
            mapboxTilePacks = mapboxUsage?.tilePacks,
        )
    }

    private suspend fun mapboxTileStoreUsage(): MapboxTileStoreUsage? =
        try {
            mapboxTileStoreUsageReader.usage()
        } catch (exception: CancellationException) {
            throw exception
        } catch (@Suppress("TooGenericExceptionCaught") exception: Exception) {
            Logger.e(exception) { "Offline: failed to read the Mapbox tile store usage." }
            null
        }

    override suspend fun renameArea(areaId: String, name: String) {
        areaDao.updateName(areaId, name)
    }

    override suspend fun followRenamedGpx(file: GpxFileItem, renamedFileUri: String) {
        areaDao.updateSource(
            kind = OfflineAreaKind.GPX.name,
            oldReference = gpxOfflineSourceReference(file.fileUri),
            newReference = gpxOfflineSourceReference(renamedFileUri),
            automaticNames = listOfNotNull(file.title, file.fileName, file.fileName.substringBeforeLast('.')),
            newName = renamedFileUri.substringAfterLast('/').substringBeforeLast('.'),
        )
    }

    override suspend fun deleteArea(areaId: String) {
        tileStore.deleteArea(areaId)
        mapboxOfflineDownloader.deleteRegions(mapboxRegionIds(areaId))
        // Last: removing the row emits the areas, whose storage must already be freed, and a delete cut short by
        // process death leaves the area listed, so it can be deleted again
        areaDao.delete(areaId)
    }

    override suspend fun deleteLeftovers() {
        // Regions first: an area's row is stored before its region, so a download starting now is never a leftover
        val regionIds = mapboxOfflineDownloader.regions().map { it.id }
        val ownedRegionIds = areaDao.getAll().flatMap { mapboxRegionIds(it.id) }.toSet()
        val leftoverRegionIds = regionIds.filterNot { it in ownedRegionIds }
        if (leftoverRegionIds.isNotEmpty()) {
            Logger.w { "Offline: deleting ${leftoverRegionIds.size} Mapbox regions without an area." }
            mapboxOfflineDownloader.deleteRegions(leftoverRegionIds)
        }
        tileStore.deleteUnrecordedFiles()
    }

    override suspend fun clearMapCache() {
        mapboxOfflineDownloader.clearAmbientCache()
    }

    /**
     * A download runs only as long as the process that started it, so a [OfflineAreaStatus.DOWNLOADING] row found
     * before this process wrote one was cut short by process death: a cut short refresh keeps the area complete. Runs
     * once, before this process starts a download.
     */
    private suspend fun resetInterruptedDownloads() {
        interruptedReset.withLock {
            if (isInterruptedReset) return
            areaDao.resetInterrupted(
                downloading = OfflineAreaStatus.DOWNLOADING.name,
                incomplete = OfflineAreaStatus.INCOMPLETE.name,
                complete = OfflineAreaStatus.COMPLETE.name,
            )
            isInterruptedReset = true
        }
    }

    /**
     * One flow per raster layer and Mapbox tileset, and one for every Mapbox style together: they share a tile region.
     */
    private fun layerDownloads(
        area: OfflineArea,
        cover: Set<MapTile>?,
        refresh: Boolean,
    ): List<Flow<Pair<List<String>, OfflineLayerProgress>>> {
        val rasterDownloads = area.layers.filterIsInstance<OfflineLayer.Raster>().map { raster ->
            layerDownload { emit ->
                rasterTileDownloader.download(area.id, raster.layer, cover, refresh).collect {
                    emit(
                        OfflineLayerProgress(
                            completed = it.stored.toLong(),
                            total = it.total.toLong(),
                            failed = it.failed.toLong(),
                            downloadedBytes = it.downloadedBytes,
                            isFinished = it.isFinished,
                        ),
                    )
                }
            }.map { listOf(raster.id) to it }
        }
        val tilesetDownloads = area.layers.filterIsInstance<OfflineLayer.MapboxTileset>().map { layer ->
            val styleUris = listOfNotNull(layer.overlay.offlineStyleUri)
            mapboxDownload(layer.regionId(area.id), styleUris, cover, refresh).map { listOf(layer.id) to it }
        }
        val styles = area.layers.filterIsInstance<OfflineLayer.MapboxStyle>()
        val styleUris = styles.mapNotNull { it.baseLayer.mapboxStyleUri }
        if (styleUris.isEmpty()) return rasterDownloads + tilesetDownloads
        val styleDownload = mapboxDownload(area.id, styleUris, cover, refresh)
            .map { styles.map(OfflineLayer::id) to it }
        return rasterDownloads + tilesetDownloads + styleDownload
    }

    private fun mapboxDownload(
        regionId: String,
        styleUris: List<String>,
        cover: Set<MapTile>?,
        refresh: Boolean,
    ): Flow<OfflineLayerProgress> =
        layerDownload { emit ->
            mapboxOfflineDownloader.download(regionId, cover, styleUris, refresh).collect {
                emit(
                    OfflineLayerProgress(
                        completed = it.completedResourceCount,
                        total = it.requiredResourceCount,
                        downloadedBytes = it.completedResourceSize,
                    ),
                )
            }
        }

    /**
     * Every region an area can have, whichever layers it was downloaded with.
     */
    private fun mapboxRegionIds(areaId: String): List<String> =
        listOf(areaId) + OverlayLayer.entries
            .filter { it.offlineStyleUri != null }
            .map { OfflineLayer.MapboxTileset(it).regionId(areaId) }

    /**
     * Ends with a finished progress, carrying the error when the layer failed.
     */
    private fun layerDownload(
        block: suspend (emit: suspend (OfflineLayerProgress) -> Unit) -> Unit,
    ): Flow<OfflineLayerProgress> =
        flow {
            var last = OfflineLayerProgress()
            val error = try {
                block { progress ->
                    last = progress
                    emit(progress)
                }
                null
            } catch (exception: CancellationException) {
                throw exception
            } catch (@Suppress("TooGenericExceptionCaught") exception: Exception) {
                Logger.w(exception) { "Offline: layer download failed." }
                exception.toDownloadError()
            }
            emit(last.copy(isFinished = true, error = error))
        }

    private fun Exception.toDownloadError(): OfflineDownloadError =
        when (this) {
            is RasterDownloadRateLimitedException -> OfflineDownloadError.RATE_LIMITED
            is RasterDownloadRefusedException -> OfflineDownloadError.REFUSED
            is MapboxOfflineException -> when (error.type) {
                MapboxOfflineErrorType.TILE_COUNT_EXCEEDED -> OfflineDownloadError.MAPBOX_TILE_COUNT_EXCEEDED
                MapboxOfflineErrorType.DISK_FULL -> OfflineDownloadError.DISK_FULL
                else -> OfflineDownloadError.OTHER
            }
            else -> OfflineDownloadError.OTHER
        }

    /**
     * The deepest zoom any raster layer needs, at least the zoom of the Mapbox region geometry.
     */
    private fun coverMaxZoom(layers: List<OfflineLayer>): Int =
        maxOf(
            MapboxOfflineDownloader.GEOMETRY_ZOOM,
            layers.filterIsInstance<OfflineLayer.Raster>().maxOfOrNull { it.layer.maxZoom } ?: 0,
        )
}

private fun MapboxTileRegion?.toStoredProgress(): OfflineLayerProgress =
    OfflineLayerProgress(
        completed = this?.completedResourceCount ?: 0L,
        total = this?.requiredResourceCount ?: 0L,
        downloadedBytes = this?.completedResourceSize ?: 0L,
    )
