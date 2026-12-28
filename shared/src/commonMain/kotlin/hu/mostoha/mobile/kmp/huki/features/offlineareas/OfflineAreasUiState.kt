package hu.mostoha.mobile.kmp.huki.features.offlineareas

import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaAge
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import kotlinx.datetime.LocalDate

data class OfflineAreasUiState(
    val isLoading: Boolean = true,
    val areas: List<OfflineAreaItem> = emptyList(),
    val storage: OfflineStorageUiModel? = null,
    val pendingDelete: OfflineAreaItem? = null,
    val pendingRefresh: OfflineAreaItem? = null,
    val pendingRename: OfflineAreaItem? = null,
    val isDeleteAllPending: Boolean = false,
) {
    val canDeleteAll: Boolean
        get() = areas.isNotEmpty()

    companion object {
        val Default = OfflineAreasUiState()
    }
}

data class OfflineAreaItem(
    val id: String,
    val name: String,
    val kind: OfflineAreaKind,
    val status: OfflineAreaStatus,
    val sizeBytes: Long,
    val rasterTiles: Int,
    /**
     * The Mapbox region's resource count, which approximates its tile packs.
     */
    val mapboxTilePacks: Long,
    val downloadedAt: LocalDate,
    val age: OfflineAreaAge,
    /**
     * The GPX file the area was downloaded for, null once it was deleted from the collection.
     */
    val gpxFileUri: String?,
    val sourceReference: String,
) {
    val canOpen: Boolean
        get() = kind == OfflineAreaKind.MANUAL || gpxFileUri != null

    val canRefresh: Boolean
        get() = status == OfflineAreaStatus.COMPLETE

    companion object {
        fun isValidName(name: String): Boolean = name.isNotBlank()
    }
}

data class OfflineStorageUiModel(
    val usedBytes: Long,
    val availableBytes: Long?,
    val mapboxTilePacks: Long,
    val mapboxTilePackLimit: Long,
) {
    /**
     * The share of the space offline maps could take, used and still free together.
     */
    val usedFraction: Float
        get() = availableBytes?.let { available ->
            if (usedBytes + available <= 0) 0f else usedBytes.toFloat() / (usedBytes + available)
        } ?: 0f

    val mapboxTilePackFraction: Float
        get() = (mapboxTilePacks.toFloat() / mapboxTilePackLimit).coerceIn(0f, 1f)
}
