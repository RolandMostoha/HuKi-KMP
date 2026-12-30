package hu.mostoha.mobile.kmp.huki.model.domain

import hu.mostoha.mobile.kmp.huki.features.offlineareadraw.OfflineAreaFrame
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.offlineLayersById
import hu.mostoha.mobile.kmp.huki.util.offlineTileCover
import hu.mostoha.mobile.kmp.huki.util.rectangleTileCover
import io.kotest.matchers.longs.shouldBeLessThanOrEqual
import org.maplibre.spatialk.units.extensions.inKilometers
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.test.Test

class OfflineLimitsTest {

    @Test
    fun `Given the largest area drawn with raster layers - When covered by any of them - Then it stays under the tile limit`() {
        val rasterLayers = offlineLayersById().values.mapNotNull { (it.layer as? OfflineLayer.Raster)?.layer }

        val widestAspect = OfflineAreaFrame.MAX_EDGE / OfflineAreaFrame.MIN_EDGE
        val largestCover = listOf(1.0, widestAspect.toDouble()).maxOf { aspect ->
            val bounds = largestAreaBounds(aspect)
            rasterLayers.maxOf { layer -> rectangleTileCover(bounds, layer.minZoom..layer.maxZoom).size.toLong() }
        }

        largestCover shouldBeLessThanOrEqual OfflineLimits.MAX_RASTER_TILES_PER_LAYER
    }

    @Test
    fun `Given the longest track allowed with raster layers - When covered by any of them - Then it stays under the tile limit`() {
        val rasterLayers = offlineLayersById().values.mapNotNull { (it.layer as? OfflineLayer.Raster)?.layer }

        val largestCover = listOf(0.0, 45.0, 90.0).maxOf { bearing ->
            val geometry = OfflineAreaGeometry.Corridor(longestTrack(bearing), OfflineArea.GPX_CORRIDOR_RADIUS)
            rasterLayers.maxOf { layer -> offlineTileCover(geometry, layer.minZoom..layer.maxZoom).size.toLong() }
        }

        largestCover shouldBeLessThanOrEqual OfflineLimits.MAX_RASTER_TILES_PER_LAYER
    }

    private fun longestTrack(bearing: Double): List<Location> {
        val radiusKm = OfflineArea.GPX_CORRIDOR_RADIUS.inKilometers
        val lengthKm =
            (OfflineLimits.MAX_RASTER_AREA_SQUARE_KILOMETERS - PI * radiusKm * radiusKm) / (2 * radiusKm)
        val radians = bearing * PI / 180
        return listOf(
            Location(NORTH_LATITUDE, WEST_LONGITUDE),
            Location(
                NORTH_LATITUDE - lengthKm * cos(radians) / KM_PER_DEGREE,
                WEST_LONGITUDE + lengthKm * sin(radians) / (KM_PER_DEGREE * cos(NORTH_LATITUDE * PI / 180)),
            ),
        )
    }

    /**
     * At Hungary's northern edge, where a square kilometre holds the most tiles.
     */
    private fun largestAreaBounds(aspect: Double): OfflineAreaBounds {
        val heightKm = sqrt(OfflineLimits.MAX_RASTER_AREA_SQUARE_KILOMETERS / aspect)
        val widthKm = heightKm * aspect
        val latitudeDelta = heightKm / KM_PER_DEGREE
        val longitudeDelta = widthKm / (KM_PER_DEGREE * cos(NORTH_LATITUDE * PI / 180))
        return OfflineAreaBounds(
            south = NORTH_LATITUDE - latitudeDelta,
            west = WEST_LONGITUDE,
            north = NORTH_LATITUDE,
            east = WEST_LONGITUDE + longitudeDelta,
        )
    }

    private companion object {
        const val KM_PER_DEGREE = 111.32
        const val NORTH_LATITUDE = 48.58
        const val WEST_LONGITUDE = 20.0
    }
}
