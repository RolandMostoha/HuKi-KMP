package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadProgress
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineStorage
import kotlinx.coroutines.flow.Flow

interface OfflineRepository {
    /**
     * Newest first.
     */
    val areas: Flow<List<OfflineArea>>

    suspend fun createArea(
        kind: OfflineAreaKind,
        sourceReference: String,
        name: String,
        layers: List<OfflineLayer>,
    ): OfflineArea

    /**
     * Downloads every layer of the area's [geometry], all at once. Run it again without [geometry] to resume: the area
     * keeps the tiles of its first start, stored tiles are skipped. A failing layer doesn't stop the others; the area
     * ends [hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus.COMPLETE] only when every layer finished without
     * failures.
     * [refresh] fetches the whole area again for an up to date map, only what changed is stored again; a complete area
     * stays complete even when the refresh fails, its tiles are still there.
     */
    fun download(
        areaId: String,
        geometry: OfflineAreaGeometry? = null,
        refresh: Boolean = false,
    ): Flow<OfflineDownloadProgress>

    /**
     * What an area's stopped download stored so far. No layer counts as finished: only a download can tell. Null for an
     * unknown area.
     */
    suspend fun storedProgress(areaId: String): OfflineDownloadProgress?

    suspend fun storage(): OfflineStorage

    /**
     * Only the name changes: the stored tiles and the Mapbox region keep the area's id.
     */
    suspend fun renameArea(areaId: String, name: String)

    /**
     * Keeps the areas of the renamed GPX [file] with it: they find their file by its path, now [renamedFileUri]. They
     * take its new name too, unless the user renamed the area.
     */
    suspend fun followRenamedGpx(file: GpxFileItem, renamedFileUri: String)

    /**
     * Removes the area's raster tiles no other area needs, and its Mapbox region.
     */
    suspend fun deleteArea(areaId: String)

    /**
     * Removes the Mapbox regions and raster tile files that belong to no area: a reset database forgets its areas, but
     * their maps stay on the disk and count towards the tile pack limit.
     */
    suspend fun deleteLeftovers()

    /**
     * Clears the map cached while browsing online, offline areas stay. Fails with [IllegalStateException].
     */
    suspend fun clearMapCache()
}
