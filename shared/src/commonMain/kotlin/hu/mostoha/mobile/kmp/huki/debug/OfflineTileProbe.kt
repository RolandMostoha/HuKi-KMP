package hu.mostoha.mobile.kmp.huki.debug

import co.touchlab.kermit.Logger
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLimits
import hu.mostoha.mobile.kmp.huki.model.domain.OfflinePolicy
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.repository.GpxRepository
import hu.mostoha.mobile.kmp.huki.repository.OfflineDownloadManager
import hu.mostoha.mobile.kmp.huki.util.downloadableRasterLayers
import hu.mostoha.mobile.kmp.huki.util.gpxOfflineSourceReference
import hu.mostoha.mobile.kmp.huki.util.manualOfflineSourceReference
import hu.mostoha.mobile.kmp.huki.util.squareBounds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlin.math.sqrt
import kotlin.time.Duration
import kotlin.time.TimeSource

/**
 * Debug only: downloads a corridor with the real downloaders, then logs how each tile server answered, per zoom. Every
 * offline area is deleted first, so the offline map starts empty.
 *
 * Without a GPX: a small Pilis corridor, every downloadable raster layer variant. With a GPX: imports it and downloads
 * every downloadable layer of the normal tile scale, Mapbox base layers included, as a full offline scenario.
 */
class OfflineTileProbe(
    private val downloadManager: OfflineDownloadManager,
    private val gpxRepository: GpxRepository,
    private val recorder: TileProbeRecorder,
) {
    suspend fun run(gpxPath: String? = null) {
        downloadManager.areas.first().forEach { downloadManager.cancel(it.id) }
        val gpx = gpxPath?.let { gpxRepository.readGpxFile(it) }
        val layers = if (gpx == null) {
            downloadableRasterLayers().map { OfflineLayer.Raster(it) }
        } else {
            allOfflineLayers()
        }
        download(
            kind = OfflineAreaKind.GPX,
            sourceReference = gpx?.let { gpxOfflineSourceReference(it.fileUri) } ?: SOURCE_REFERENCE,
            name = gpx?.title ?: gpx?.fileName ?: AREA_NAME,
            layers = layers,
            geometry = OfflineAreaGeometry.Corridor(gpx?.locations ?: PATH, OfflineArea.GPX_CORRIDOR_RADIUS),
        )
    }

    /**
     * Downloads only the layer of [layerId], for a square of the largest area it allows, and logs a `RESULT` line.
     */
    suspend fun runLargestArea(layerId: String) {
        val layer = allOfflineLayers().firstOrNull { it.id == layerId }
        if (layer == null) {
            Logger.e { "$TAG: Unknown layer $layerId, use one of ${allOfflineLayers().joinToString { it.id }}" }
            return
        }
        downloadManager.areas.first().forEach { downloadManager.cancel(it.id) }
        val squareKilometers = when (layer) {
            is OfflineLayer.Mapbox -> OfflineLimits.MAX_AREA_SQUARE_KILOMETERS
            is OfflineLayer.Raster -> OfflineLimits.MAX_RASTER_AREA_SQUARE_KILOMETERS
        }
        val bounds = squareBounds(LARGEST_AREA_CENTER, sqrt(squareKilometers) * METERS_PER_KILOMETER)
        download(
            kind = OfflineAreaKind.MANUAL,
            sourceReference = manualOfflineSourceReference(bounds),
            name = AREA_NAME,
            layers = listOf(layer),
            geometry = OfflineAreaGeometry.Rectangle(bounds),
        )
    }

    private suspend fun download(
        kind: OfflineAreaKind,
        sourceReference: String,
        name: String,
        layers: List<OfflineLayer>,
        geometry: OfflineAreaGeometry,
    ) {
        Logger.i { "$TAG: Started $name: ${layers.joinToString { it.id }}" }
        recorder.start()
        val startMark = TimeSource.Monotonic.markNow()
        val areaId = downloadManager.start(kind, sourceReference, name, layers, geometry)
        var loggedPercent = -1
        val progress = downloadManager.progress
            .mapNotNull { it[areaId] }
            .onEach { progress ->
                val percent = (progress.fraction * PERCENT).toInt()
                if (percent / PROGRESS_LOG_STEP > loggedPercent / PROGRESS_LOG_STEP) {
                    loggedPercent = percent
                    Logger.i { "$TAG: $percent%, ${progress.downloadedBytes / BYTES_PER_MB} MB" }
                }
            }
            .first { it.layers.isNotEmpty() && it.isFinished }
        val duration = startMark.elapsedNow()
        val samples = recorder.stop()
        layers.forEach { layer ->
            val layerProgress = progress.layers[layer.id] ?: return@forEach
            when (layer) {
                is OfflineLayer.Mapbox -> reportMapbox(layer.id, layerProgress)
                is OfflineLayer.Raster -> report(
                    layer.layer.layerKey,
                    layerProgress,
                    samples.filter { it.layerKey == layer.layer.layerKey },
                )
            }
        }
        layers.singleOrNull()?.let { reportResult(it.id, progress.layers.getValue(it.id), duration, samples) }
        Logger.i { "$TAG: Done" }
    }

    private fun allOfflineLayers(): List<OfflineLayer> {
        val mapboxLayers = BaseLayer.entries
            .filter { it.offlinePolicy == OfflinePolicy.MAPBOX_TILESTORE }
            .map { OfflineLayer.MapboxStyle(it) }
        val rasterBaseMaps = BaseLayer.entries
            .mapNotNull { it.rasterBaseMap }
            .filter { it.offlinePolicy.isDownloadable }
            .map { OfflineLayer.Raster(it.toOfflineRasterLayer()) }
        val overlays = OverlayLayer.entries
            .mapNotNull { it.toOfflineLayer() }
        return mapboxLayers + rasterBaseMaps + overlays
    }

    /**
     * One line per run for `android_offline_max_download_test.sh`.
     */
    private fun reportResult(
        id: String,
        progress: OfflineLayerProgress,
        duration: Duration,
        samples: List<TileProbeSample>,
    ) {
        val statuses = samples.groupingBy { it.status }.eachCount().entries
            .sortedBy { it.key }
            .joinToString(" ") { "${it.key}x${it.value}" }
        Logger.i {
            "$TAG: RESULT|$id|${progress.error ?: "OK"}|${progress.completed}|${progress.total}|${progress.failed}|" +
                "${progress.downloadedBytes}|${duration.inWholeSeconds}|$statuses"
        }
    }

    private fun reportMapbox(id: String, progress: OfflineLayerProgress) {
        Logger.i {
            "$TAG: $id: ${progress.error ?: "OK"}, ${progress.completed}/${progress.total} resources, " +
                "${progress.downloadedBytes / BYTES_PER_MB} MB"
        }
    }

    private fun report(layerKey: String, progress: OfflineLayerProgress, samples: List<TileProbeSample>) {
        Logger.i(TAG) {
            "$layerKey: ${progress.error ?: "OK"}, ${progress.completed}/${progress.total} tiles, " +
                "${progress.failed} failed, ${progress.downloadedBytes / BYTES_PER_KB} KB, ${samples.size} requests"
        }
        samples.groupBy { it.zoom }.entries.sortedBy { it.key }.forEach { (zoom, zoomSamples) ->
            val statuses = zoomSamples.groupingBy { it.status }.eachCount().entries
                .joinToString { "${it.key}×${it.value}" }
            val sizes = zoomSamples.filter { it.status == HTTP_OK }.mapNotNull { it.contentLength }
            val averageSize = if (sizes.isEmpty()) "n/a" else "${sizes.average().toLong()} B"
            val latencies = zoomSamples.map { it.latencyMillis }.sorted()
            Logger.i(TAG) {
                "$layerKey z$zoom: ${zoomSamples.size} req [$statuses], avg $averageSize, " +
                    "latency median ${latencies[latencies.size / 2]} ms, max ${latencies.last()} ms"
            }
        }
        samples.flatMap { it.notableHeaders }.distinct().take(MAX_HEADER_LINES).forEach { header ->
            Logger.i { "$TAG: $layerKey header: $header" }
        }
    }

    private companion object {
        const val TAG = "TileProbe"
        const val AREA_NAME = "Tile probe"
        const val METERS_PER_KILOMETER = 1000
        const val SOURCE_REFERENCE = "debug:tile-probe"
        const val HTTP_OK = 200
        const val BYTES_PER_KB = 1024
        const val BYTES_PER_MB = 1024 * 1024
        const val PERCENT = 100
        const val PROGRESS_LOG_STEP = 5
        const val MAX_HEADER_LINES = 8

        /**
         * Dobogókő: forest, towns, dense trails and the Danube.
         */
        val LARGEST_AREA_CENTER = Location(47.7193, 18.8980)

        /**
         * Dobogókő → Rám-szakadék → Dömös, ~6 km: trails, forest, a village and the Danube in one corridor.
         */
        val PATH = listOf(
            Location(47.7193, 18.8980),
            Location(47.7262, 18.9095),
            Location(47.7340, 18.9230),
            Location(47.7480, 18.9215),
            Location(47.7640, 18.9120),
        )
    }
}
