package hu.mostoha.mobile.kmp.huki.features.offlinedownload

import dev.icerock.moko.resources.ImageResource
import dev.icerock.moko.resources.StringResource
import dev.icerock.moko.resources.desc.Resource
import dev.icerock.moko.resources.desc.ResourceFormatted
import dev.icerock.moko.resources.desc.StringDesc
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineCountUnit
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadError
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLimits
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineStorage
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineSourceReference
import hu.mostoha.mobile.kmp.huki.util.formatter.DistanceFormatter
import hu.mostoha.mobile.kmp.huki.util.formatter.FileSizeFormatter
import hu.mostoha.mobile.kmp.huki.util.formatter.RemainingTimeFormatter
import kotlin.time.Duration

data class OfflineDownloadUiState(
    val areaId: String? = null,
    val kind: OfflineAreaKind = OfflineAreaKind.GPX,
    val step: OfflineDownloadStep = OfflineDownloadStep.SELECT_LAYERS,
    val options: List<OfflineLayerOption> = emptyList(),
    val layerDownloads: List<OfflineLayerDownload> = emptyList(),
    val fraction: Float = 0f,
    /**
     * Downloaded by this app session, `null` for an area downloaded before.
     */
    val downloadedBytes: Long? = null,
    val isComplete: Boolean = false,
    /**
     * Paused by the user while downloading: it continues only on resume.
     */
    val isPaused: Boolean = false,
    val isCancelConfirmShown: Boolean = false,
    val isStarting: Boolean = false,
    /**
     * Null until the download's pace is known.
     */
    val remainingTime: Duration? = null,
    /**
     * Downloads and retries wait for internet.
     */
    val isOffline: Boolean = false,
    /**
     * The device's free space when the sheet opened, null when the platform can't tell.
     */
    val availableBytes: Long? = null,
    /**
     * The Mapbox tile packs stored for every area, null while unknown.
     */
    val usedTilePacks: Long? = null,
    /**
     * What a GPX track's download covers, null until measured. A drawn area is limited by its drawing.
     */
    val trackAreaSquareKilometers: Double? = null,
    /**
     * The track or area this state belongs to, null until one is opened.
     */
    val sourceReference: String? = null,
) {
    /**
     * False for the moment a sheet still sees no state, or the one of the track opened before.
     */
    fun isOpenedFor(source: OfflineDownloadSource): Boolean = sourceReference == source.toOfflineSourceReference()

    val isDownloadEnabled: Boolean
        get() = !isStarting &&
            !isOffline &&
            !isLimitPending &&
            downloadLimit == null &&
            options.any { it.isSelected }

    /**
     * A long track's tiles and packs are still being counted. A drawn area is limited by its size already.
     */
    private val isLimitPending: Boolean
        get() = kind == OfflineAreaKind.GPX &&
            (trackAreaSquareKilometers == null || isSelectedEstimateLoading)

    private val isSelectedEstimateLoading: Boolean
        get() = options.any { it.isSelected && it.estimate is OfflineSizeEstimate.Loading }

    /**
     * The selected layer that allows only a smaller area, null when every one comes from Mapbox.
     */
    val areaLimitingLayer: OfflineLayerOption?
        get() = options.firstOrNull { it.isSelected && it.isRaster }

    val maxAreaSquareKilometers: Double
        get() = when (areaLimitingLayer) {
            null -> OfflineLimits.MAX_AREA_SQUARE_KILOMETERS
            else -> OfflineLimits.MAX_RASTER_AREA_SQUARE_KILOMETERS
        }

    val hasDownloadableLayers: Boolean
        get() = options.any { !it.isOnlineOnly }

    /**
     * Why the selected layers can't be downloaded, checked before the download starts.
     */
    val downloadLimit: OfflineDownloadLimit?
        get() {
            val selected = options.filter { it.isSelected }
            val maxLayerTiles = selected.maxOfOrNull { it.count(OfflineCountUnit.TILES) ?: 0 } ?: 0
            val packs = selected.sumOf { it.count(OfflineCountUnit.PACKS) ?: 0 }
            val trackArea = trackAreaSquareKilometers ?: 0.0
            return when {
                trackArea > maxAreaSquareKilometers -> OfflineDownloadLimit.TRACK_AREA_TOO_LARGE
                maxLayerTiles > OfflineLimits.MAX_RASTER_TILES_PER_LAYER -> OfflineDownloadLimit.TOO_MANY_TILES
                packs > OfflineStorage.MAPBOX_TILE_PACK_LIMIT -> OfflineDownloadLimit.TOO_MANY_PACKS
                packs > (freeTilePacks ?: Long.MAX_VALUE) -> OfflineDownloadLimit.NOT_ENOUGH_PACKS
                isOverStorage -> OfflineDownloadLimit.NOT_ENOUGH_STORAGE
                else -> null
            }
        }

    private val freeTilePacks: Long?
        get() = usedTilePacks?.let { (OfflineStorage.MAPBOX_TILE_PACK_LIMIT - it).coerceAtLeast(0) }

    private val isOverStorage: Boolean
        get() {
            val total = totalEstimate as? OfflineSizeEstimate.Ready ?: return false
            val available = availableBytes ?: return false
            return total.sizeBytes + OfflineLimits.STORAGE_RESERVE_BYTES > available
        }

    val downloadLimitText: StringDesc?
        get() = when (downloadLimit) {
            OfflineDownloadLimit.TRACK_AREA_TOO_LARGE -> trackAreaLimitText
            OfflineDownloadLimit.TOO_MANY_TILES,
            OfflineDownloadLimit.TOO_MANY_PACKS,
            -> StringDesc.Resource(
                when (kind) {
                    OfflineAreaKind.GPX -> SharedRes.strings.offline_download_limit_track_too_long
                    OfflineAreaKind.MANUAL -> SharedRes.strings.offline_download_limit_area_too_large
                },
            )
            OfflineDownloadLimit.NOT_ENOUGH_PACKS -> StringDesc.ResourceFormatted(
                SharedRes.strings.offline_download_limit_packs,
                (freeTilePacks ?: 0L).toString(),
            )
            OfflineDownloadLimit.NOT_ENOUGH_STORAGE -> StringDesc.ResourceFormatted(
                SharedRes.strings.offline_download_limit_storage,
                FileSizeFormatter.formatSize(availableBytes ?: 0L),
            )
            null -> null
        }

    private val trackAreaLimitText: StringDesc
        get() {
            val maxArea = DistanceFormatter.formatArea(maxAreaSquareKilometers)
            return when (val layer = areaLimitingLayer) {
                null -> StringDesc.ResourceFormatted(SharedRes.strings.offline_area_draw_too_large, maxArea)
                else -> StringDesc.ResourceFormatted(
                    SharedRes.strings.offline_area_draw_too_large_for_layer,
                    StringDesc.Resource(layer.title),
                    maxArea,
                )
            }
        }

    /**
     * Freeing space in Offline areas lets the download go on: before it starts, or after a layer ran out of space.
     */
    val canManageAreas: Boolean
        get() = when (step) {
            OfflineDownloadStep.SELECT_LAYERS -> downloadLimit?.isOutOfSpace == true
            OfflineDownloadStep.DOWNLOADING -> false
            OfflineDownloadStep.DONE -> layerDownloads.any { it.failure?.isOutOfSpace == true }
        }

    /**
     * Of the selected layers: ready once every one of them is.
     */
    val totalEstimate: OfflineSizeEstimate
        get() {
            val estimates = options.filter { it.isSelected }.map { it.estimate }
            return when {
                estimates.any { it is OfflineSizeEstimate.Loading } -> OfflineSizeEstimate.Loading
                estimates.any { it is OfflineSizeEstimate.Unavailable } -> OfflineSizeEstimate.Unavailable
                else -> {
                    val ready = estimates.filterIsInstance<OfflineSizeEstimate.Ready>()
                    val counts = buildMap {
                        OfflineCountUnit.entries.forEach { unit ->
                            val unitCounts = ready.mapNotNull { it.counts[unit] }
                            if (unitCounts.isNotEmpty()) put(unit, unitCounts.sum())
                        }
                    }
                    OfflineSizeEstimate.Ready(counts, ready.sumOf { it.sizeBytes })
                }
            }
        }

    /**
     * The downloading layers' estimated size, null while any of them is unknown.
     */
    val expectedBytes: Long?
        get() = layerDownloads.takeIf { it.isNotEmpty() }?.map { it.expectedBytes }
            ?.takeIf { sizes -> sizes.all { it != null } }
            ?.sumOf { it ?: 0L }

    val remainingTimeText: StringDesc?
        get() = remainingTime?.let(RemainingTimeFormatter::format)

    companion object {
        val Default = OfflineDownloadUiState()

        /**
         * A drawn area's layers before its first estimate: the panel has its final height from the start.
         */
        fun pendingArea(baseLayer: BaseLayer, visibleOverlays: List<OverlayLayer>): OfflineDownloadUiState =
            OfflineDownloadUiState(
                step = OfflineDownloadStep.SELECT_LAYERS,
                options = offlineLayerOptions(baseLayer, visibleOverlays),
                kind = OfflineAreaKind.MANUAL,
            )
    }
}

enum class OfflineDownloadLimit {
    /**
     * The track's surroundings are larger than the selected layers allow.
     */
    TRACK_AREA_TOO_LARGE,

    /**
     * A raster layer would request more than [OfflineLimits.MAX_RASTER_TILES_PER_LAYER] tiles.
     */
    TOO_MANY_TILES,

    /**
     * More Mapbox tile packs than a device may store, even without any other area.
     */
    TOO_MANY_PACKS,

    /**
     * It would fit without the packs other areas use.
     */
    NOT_ENOUGH_PACKS,
    NOT_ENOUGH_STORAGE,
    ;

    val isOutOfSpace: Boolean
        get() = this == NOT_ENOUGH_PACKS || this == NOT_ENOUGH_STORAGE
}

enum class OfflineDownloadStep {
    SELECT_LAYERS,
    DOWNLOADING,

    /**
     * Finished, complete or with missing tiles to download again.
     */
    DONE,
}

data class OfflineLayerOption(
    val id: String,
    val title: StringResource,
    val image: ImageResource,
    val kind: OfflineLayerKind,
    val isSelected: Boolean,
    val estimate: OfflineSizeEstimate = OfflineSizeEstimate.Loading,
    /**
     * Shown but never downloaded: its tile server forbids offline use, e.g. Mapnik.
     */
    val isOnlineOnly: Boolean = false,
    /**
     * Comes from a volunteer-run tile server, not from Mapbox.
     */
    val isRaster: Boolean = false,
) {
    fun count(unit: OfflineCountUnit): Long? = (estimate as? OfflineSizeEstimate.Ready)?.counts?.get(unit)
}

enum class OfflineLayerKind {
    BASE_MAP,
    OVERLAY,
}

sealed interface OfflineSizeEstimate {
    data object Loading : OfflineSizeEstimate

    /**
     * [counts] has an entry per unit its layers count in: tiles, Mapbox tile packs or both for a total.
     */
    data class Ready(
        val counts: Map<OfflineCountUnit, Long>,
        val sizeBytes: Long,
    ) : OfflineSizeEstimate {
        /**
         * Other areas already store everything it needs.
         */
        val isAlreadyDownloaded: Boolean
            get() = counts.isNotEmpty() && counts.values.all { it == 0L }
    }

    /**
     * The tiles already stored couldn't be read.
     */
    data object Unavailable : OfflineSizeEstimate
}

data class OfflineLayerDownload(
    val id: String,
    val title: StringResource,
    val image: ImageResource,
    val unit: OfflineCountUnit,
    val fraction: Float,
    val completedCount: Long = 0,
    val totalCount: Long = 0,
    val downloadedBytes: Long? = null,
    /**
     * What it downloaded and still has to, null without a size estimate.
     */
    val expectedBytes: Long? = null,
    val isComplete: Boolean = false,
    val hasFailed: Boolean = false,
    /**
     * Why it stopped, null for a layer that only missed some tiles.
     */
    val failure: OfflineDownloadError? = null,
) {
    val failureText: StringResource
        get() = when (failure) {
            OfflineDownloadError.RATE_LIMITED -> SharedRes.strings.offline_download_layer_failed_rate_limited
            OfflineDownloadError.REFUSED -> SharedRes.strings.offline_download_layer_failed_refused
            OfflineDownloadError.MAPBOX_TILE_COUNT_EXCEEDED ->
                SharedRes.strings.offline_download_layer_failed_pack_limit
            OfflineDownloadError.NO_CONNECTION -> SharedRes.strings.offline_download_layer_failed_no_connection
            OfflineDownloadError.DISK_FULL -> SharedRes.strings.offline_download_layer_failed_disk_full
            OfflineDownloadError.OTHER, null -> SharedRes.strings.offline_download_layer_failed
        }
}

private val OfflineDownloadError.isOutOfSpace: Boolean
    get() = this == OfflineDownloadError.MAPBOX_TILE_COUNT_EXCEEDED || this == OfflineDownloadError.DISK_FULL
