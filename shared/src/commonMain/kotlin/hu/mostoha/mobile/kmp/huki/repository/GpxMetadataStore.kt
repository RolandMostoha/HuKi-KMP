package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.data.GpxLandscapeEntry
import hu.mostoha.mobile.kmp.huki.model.data.GpxMetadataEntry
import hu.mostoha.mobile.kmp.huki.model.data.GpxMetadataModel

/**
 * Persists lightweight attributes in `FileKit.filesDir/gpx/metadata.json` for imported GPX files.
 * Goals: cache for GPX attributes + non-cloud based GPX migration.
 */
interface GpxMetadataStore {

    /**
     * Records a freshly opened track, overwriting any earlier entry with the same trackId.
     */
    suspend fun recordOpened(entry: GpxMetadataEntry)

    /**
     * Records landscape lookups, overwriting any earlier entry with the same trackId.
     */
    suspend fun recordLandscapes(entries: List<GpxLandscapeEntry>)

    /**
     * Points the attributes of [trackId] at its new [fileName], keeping when it was last opened.
     */
    suspend fun recordRenamed(trackId: String, fileName: String)

    /**
     * @return the full [GpxMetadataModel] so callers can pick the attributes they need.
     */
    suspend fun getMetadata(): GpxMetadataModel

    /**
     * Drops attributes whose trackId is not present in [trackIds] (files that no longer exist).
     */
    suspend fun remove(trackIds: Set<String>)

    /**
     * Drops the attributes of a single deleted file. Keyed on [trackId] because a file name can repeat
     * across origins.
     */
    suspend fun removeByTrackId(trackId: String)
}
