package hu.mostoha.mobile.kmp.huki.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import hu.mostoha.mobile.kmp.huki.model.db.OfflineAreaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflineAreaDao {
    @Upsert
    suspend fun upsert(entity: OfflineAreaEntity)

    @Query("SELECT * FROM offline_area ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<OfflineAreaEntity>>

    @Query("SELECT * FROM offline_area")
    suspend fun getAll(): List<OfflineAreaEntity>

    @Query("SELECT * FROM offline_area WHERE id = :id")
    suspend fun getById(id: String): OfflineAreaEntity?

    @Query("UPDATE offline_area SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    @Query("UPDATE offline_area SET status = :status, downloadedAt = :downloadedAt WHERE id = :id")
    suspend fun updateDownloaded(id: String, status: String, downloadedAt: Long)

    /**
     * Sets the [downloading] rows to [complete] when they finished a download before, to [incomplete] otherwise.
     */
    @Query(
        "UPDATE offline_area SET status = CASE WHEN downloadedAt IS NULL THEN :incomplete ELSE :complete END " +
            "WHERE status = :downloading",
    )
    suspend fun resetInterrupted(downloading: String, incomplete: String, complete: String)

    @Query("UPDATE offline_area SET name = :name WHERE id = :id")
    suspend fun updateName(id: String, name: String)

    /**
     * An area still named one of [automaticNames] takes [newName], a name the user gave it stays.
     */
    @Query(
        "UPDATE offline_area SET sourceReference = :newReference, " +
            "name = CASE WHEN name IN (:automaticNames) THEN :newName ELSE name END " +
            "WHERE kind = :kind AND sourceReference = :oldReference",
    )
    suspend fun updateSource(
        kind: String,
        oldReference: String,
        newReference: String,
        automaticNames: List<String>,
        newName: String,
    )

    @Query("DELETE FROM offline_area WHERE id = :id")
    suspend fun delete(id: String)
}
