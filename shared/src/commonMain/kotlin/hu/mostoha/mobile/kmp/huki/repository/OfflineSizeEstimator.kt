package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerEstimate

interface OfflineSizeEstimator {
    /**
     * What downloading [layer] within [geometry] would add, calculated on the device: works offline.
     */
    suspend fun estimate(layer: OfflineLayer, geometry: OfflineAreaGeometry): OfflineLayerEstimate

    /**
     * The ground [geometry] covers, the same size the map shows for it.
     */
    suspend fun areaSquareKilometers(geometry: OfflineAreaGeometry): Double
}
