package hu.mostoha.mobile.kmp.huki.model.db

import androidx.room.Entity
import androidx.room.Index

/**
 * A tile an offline area needs. A tile is deleted only when no area needs it any more.
 */
@Entity(
    tableName = "offline_area_tile",
    primaryKeys = ["areaId", "layerKey", "z", "x", "y"],
    indices = [Index("layerKey", "z", "x", "y")],
)
data class OfflineAreaTileEntity(
    val areaId: String,
    val layerKey: String,
    val z: Int,
    val x: Int,
    val y: Int,
)
