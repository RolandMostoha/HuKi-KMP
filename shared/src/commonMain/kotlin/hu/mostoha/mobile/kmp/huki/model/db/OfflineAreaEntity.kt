package hu.mostoha.mobile.kmp.huki.model.db

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * [layerIds] is a comma-separated list of `OfflineLayer.id`s.
 * [downloadedAt] is when a download or refresh last finished fully, null before the first one.
 */
@Entity(tableName = "offline_area")
data class OfflineAreaEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val sourceReference: String,
    val name: String,
    val corridorRadiusMeters: Double,
    val layerIds: String,
    val status: String,
    val createdAt: Long,
    val downloadedAt: Long? = null,
)
