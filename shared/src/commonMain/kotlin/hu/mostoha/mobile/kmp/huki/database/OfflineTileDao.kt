package hu.mostoha.mobile.kmp.huki.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import hu.mostoha.mobile.kmp.huki.model.db.OfflineAreaTileEntity
import hu.mostoha.mobile.kmp.huki.model.db.OfflineAreaTileEtag
import hu.mostoha.mobile.kmp.huki.model.db.OfflineTileEntity

@Dao
abstract class OfflineTileDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertAreaTiles(entities: List<OfflineAreaTileEntity>)

    @Upsert
    abstract suspend fun upsertTile(entity: OfflineTileEntity)

    @Query(
        "SELECT a.* FROM offline_area_tile a WHERE a.areaId = :areaId AND a.layerKey = :layerKey AND NOT EXISTS " +
            "(SELECT 1 FROM offline_tile t WHERE t.layerKey = a.layerKey AND t.z = a.z AND t.x = a.x AND t.y = a.y)",
    )
    abstract suspend fun getMissingAreaTiles(areaId: String, layerKey: String): List<OfflineAreaTileEntity>

    @Query(
        "SELECT a.z, a.x, a.y, t.etag FROM offline_area_tile a LEFT JOIN offline_tile t " +
            "ON t.layerKey = a.layerKey AND t.z = a.z AND t.x = a.x AND t.y = a.y " +
            "WHERE a.areaId = :areaId AND a.layerKey = :layerKey",
    )
    abstract suspend fun getAreaTileEtags(areaId: String, layerKey: String): List<OfflineAreaTileEtag>

    @Query("SELECT COUNT(*) FROM offline_area_tile WHERE areaId = :areaId AND layerKey = :layerKey")
    abstract suspend fun countAreaTiles(areaId: String, layerKey: String): Int

    @Query(
        "SELECT COUNT(*) FROM offline_tile t JOIN offline_area_tile a " +
            "ON t.layerKey = a.layerKey AND t.z = a.z AND t.x = a.x AND t.y = a.y WHERE a.areaId = :areaId",
    )
    abstract suspend fun countStoredAreaTiles(areaId: String): Int

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM offline_tile")
    abstract suspend fun getTotalSizeBytes(): Long

    @Query("SELECT * FROM offline_tile")
    abstract suspend fun getAllTiles(): List<OfflineTileEntity>

    @Query(
        "SELECT t.* FROM offline_tile t JOIN offline_area_tile a " +
            "ON t.layerKey = a.layerKey AND t.z = a.z AND t.x = a.x AND t.y = a.y WHERE a.areaId = :areaId",
    )
    abstract suspend fun getAreaTiles(areaId: String): List<OfflineTileEntity>

    @Query("DELETE FROM offline_tile WHERE layerKey = :layerKey AND z = :z AND x = :x AND y = :y")
    abstract suspend fun deleteTile(
        layerKey: String,
        z: Int,
        x: Int,
        y: Int,
    )

    @Transaction
    open suspend fun deleteTiles(layerKey: String, tiles: List<Triple<Int, Int, Int>>) {
        tiles.forEach { (z, x, y) -> deleteTile(layerKey, z, x, y) }
    }

    @Query("DELETE FROM offline_area_tile WHERE areaId = :areaId")
    abstract suspend fun deleteAreaTiles(areaId: String)

    @Query(
        "SELECT * FROM offline_tile t WHERE NOT EXISTS (SELECT 1 FROM offline_area_tile a " +
            "WHERE a.layerKey = t.layerKey AND a.z = t.z AND a.x = t.x AND a.y = t.y)",
    )
    abstract suspend fun getOrphanTiles(): List<OfflineTileEntity>

    @Query(
        "DELETE FROM offline_tile WHERE NOT EXISTS (SELECT 1 FROM offline_area_tile a " +
            "WHERE a.layerKey = offline_tile.layerKey AND a.z = offline_tile.z " +
            "AND a.x = offline_tile.x AND a.y = offline_tile.y)",
    )
    abstract suspend fun deleteOrphanTiles()

    /**
     * Removes the area's tile references and returns the tiles no other area needs, already removed from the table.
     */
    @Transaction
    open suspend fun deleteArea(areaId: String): List<OfflineTileEntity> {
        deleteAreaTiles(areaId)
        val orphans = getOrphanTiles()
        deleteOrphanTiles()
        return orphans
    }
}
