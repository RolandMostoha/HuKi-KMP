package hu.mostoha.mobile.kmp.huki.repository

import dev.icerock.moko.resources.FileResource
import hu.mostoha.mobile.kmp.huki.model.domain.GpxDetails
import hu.mostoha.mobile.kmp.huki.model.domain.GpxFileItem
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlan
import hu.mostoha.mobile.kmp.huki.model.domain.RoutePlannerProfile

interface GpxRepository {
    suspend fun readGpxFile(uri: String): GpxDetails

    suspend fun readBundledGpxFile(file: FileResource): GpxDetails

    /**
     * Reads a sandbox GPX without recording it as opened, so the file and its collection order stay untouched.
     */
    suspend fun peekGpxFile(uri: String): GpxDetails

    suspend fun saveRoutePlan(
        routePlan: RoutePlan,
        stopPlaceNames: List<String?>,
        routeProfile: RoutePlannerProfile,
        stopComments: List<String?> = emptyList(),
    ): String

    suspend fun getGpxFiles(): List<GpxFileItem>

    suspend fun getRecentGpxFiles(limit: Int): List<GpxFileItem>

    /**
     * Renames a sandbox GPX to [fileName], keeping its collection history.
     *
     * @return the uri of the renamed file.
     */
    suspend fun renameGpxFile(fileUri: String, trackId: String, fileName: String): String

    /**
     * Deletes a sandbox GPX and its cached attributes. Keyed on the uri and [trackId] rather than the file
     * name, which can repeat across origins.
     */
    suspend fun deleteGpxFile(fileUri: String, trackId: String)
}
