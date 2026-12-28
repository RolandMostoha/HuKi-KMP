package hu.mostoha.mobile.kmp.huki.database

import hu.mostoha.mobile.kmp.huki.model.db.OfflineAreaEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakeOfflineAreaDao : OfflineAreaDao {
    val entities = MutableStateFlow<Map<String, OfflineAreaEntity>>(emptyMap())
    val statusHistory = mutableListOf<String>()

    override suspend fun upsert(entity: OfflineAreaEntity) {
        entities.value += entity.id to entity
    }

    override fun observeAll(): Flow<List<OfflineAreaEntity>> = entities.map { it.values.sortedByDescending(OfflineAreaEntity::createdAt) }

    override suspend fun getAll(): List<OfflineAreaEntity> = entities.value.values.toList()

    override suspend fun getById(id: String): OfflineAreaEntity? = entities.value[id]

    override suspend fun updateStatus(id: String, status: String) {
        statusHistory += status
        val entity = entities.value[id] ?: return
        entities.value += id to entity.copy(status = status)
    }

    override suspend fun updateDownloaded(id: String, status: String, downloadedAt: Long) {
        statusHistory += status
        val entity = entities.value[id] ?: return
        entities.value += id to entity.copy(status = status, downloadedAt = downloadedAt)
    }

    override suspend fun resetInterrupted(downloading: String, incomplete: String, complete: String) {
        entities.value = entities.value.mapValues { (_, entity) ->
            when {
                entity.status != downloading -> entity
                entity.downloadedAt == null -> entity.copy(status = incomplete)
                else -> entity.copy(status = complete)
            }
        }
    }

    override suspend fun updateName(id: String, name: String) {
        val entity = entities.value[id] ?: return
        entities.value += id to entity.copy(name = name)
    }

    override suspend fun updateSource(
        kind: String,
        oldReference: String,
        newReference: String,
        automaticNames: List<String>,
        newName: String,
    ) {
        entities.value = entities.value.mapValues { (_, entity) ->
            if (entity.kind == kind && entity.sourceReference == oldReference) {
                val name = if (entity.name in automaticNames) newName else entity.name
                entity.copy(sourceReference = newReference, name = name)
            } else {
                entity
            }
        }
    }

    override suspend fun delete(id: String) {
        entities.value -= id
    }
}
