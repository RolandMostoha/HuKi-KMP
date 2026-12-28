package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerEstimate
import kotlinx.coroutines.CompletableDeferred

/**
 * Answers each layer id from [estimates]; a missing one waits until [complete] is called for it.
 */
class FakeOfflineSizeEstimator(
    estimates: Map<String, Result<OfflineLayerEstimate>> = emptyMap(),
    private val areaSquareKilometers: Double = 12.0,
) : OfflineSizeEstimator {
    private val estimates = estimates.toMutableMap()
    val estimatedLayerIds = mutableListOf<String>()
    val estimatedGeometries = mutableListOf<OfflineAreaGeometry>()
    private val pending = mutableMapOf<String, CompletableDeferred<OfflineLayerEstimate>>()

    override suspend fun estimate(layer: OfflineLayer, geometry: OfflineAreaGeometry): OfflineLayerEstimate {
        estimatedLayerIds += layer.id
        estimatedGeometries += geometry
        estimates[layer.id]?.let { return it.getOrThrow() }
        return pending.getOrPut(layer.id) { CompletableDeferred() }.await()
    }

    override suspend fun areaSquareKilometers(geometry: OfflineAreaGeometry): Double = areaSquareKilometers

    fun setEstimate(layerId: String, estimate: Result<OfflineLayerEstimate>) {
        estimates[layerId] = estimate
    }

    fun complete(layerId: String, estimate: OfflineLayerEstimate) {
        pending.getOrPut(layerId) { CompletableDeferred() }.complete(estimate)
    }
}
