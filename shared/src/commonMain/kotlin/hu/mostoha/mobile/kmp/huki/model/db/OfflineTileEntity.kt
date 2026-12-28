package hu.mostoha.mobile.kmp.huki.model.db

import androidx.room.Entity

/**
 * A raster tile on disk, or a transparent tile kept only as this row ([isEmpty], no file).
 */
@Entity(tableName = "offline_tile", primaryKeys = ["layerKey", "z", "x", "y"])
data class OfflineTileEntity(
    val layerKey: String,
    val z: Int,
    val x: Int,
    val y: Int,
    val isEmpty: Boolean,
    val sizeBytes: Long,
    val etag: String?,
    val downloadedAt: Long,
)
