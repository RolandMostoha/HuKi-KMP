package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.network.NetworkResult
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToLong
import kotlin.time.Duration.Companion.seconds

/**
 * Names a hand-drawn offline area after the settlement under its center, by its coordinates offline.
 */
class OfflineAreaNameResolver(private val geocodingRepository: GeocodingRepository) {

    suspend fun name(center: Location): String {
        val place = withTimeoutOrNull(GEOCODING_TIMEOUT) {
            (geocodingRepository.reverseGeocode(center) as? NetworkResult.Success)?.data
        }
        return place?.address?.city
            ?: place?.displayPlace
            ?: place?.address?.county
            ?: "${center.latitude.rounded()}, ${center.longitude.rounded()}"
    }

    private fun Double.rounded(): Double = (this * COORDINATE_PRECISION).roundToLong() / COORDINATE_PRECISION

    companion object {
        private val GEOCODING_TIMEOUT = 3.seconds
        private const val COORDINATE_PRECISION = 10_000.0
    }
}
