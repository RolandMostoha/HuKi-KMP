package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.MapboxStoredPack
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineArea
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaGeometry
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaKind
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaStatus
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineCountUnit
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLayerEstimate
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.mapper.toOfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.util.OFFLINE_MIN_ZOOM
import hu.mostoha.mobile.kmp.huki.util.averageRasterTileBytes
import hu.mostoha.mobile.kmp.huki.util.corridorTileCover
import hu.mostoha.mobile.kmp.huki.util.mapboxPackLevels
import hu.mostoha.mobile.kmp.huki.util.offlineTileCover
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.maplibre.spatialk.units.extensions.kilometers
import kotlin.test.Test
import kotlin.time.Instant

class DefaultOfflineSizeEstimatorTest {

    private val testDispatcher = StandardTestDispatcher()
    private val tileStore = FakeOfflineTileStore()
    private val usageReader = FakeMapboxTileStoreUsageReader()

    @Test
    fun `Given no stored tiles - When raster layer estimated - Then every corridor tile counts at the layer average`() {
        runTest(testDispatcher) {
            val cover = freemapCover()

            val actual = estimator().estimate(FREEMAP, CORRIDOR)

            actual shouldBe OfflineLayerEstimate(
                count = cover.size.toLong(),
                unit = OfflineCountUnit.TILES,
                sizeBytes = cover.size * averageRasterTileBytes(FREEMAP.layer.layerKey),
            )
        }
    }

    @Test
    fun `Given stored tiles - When raster layer estimated - Then only the missing ones count`() {
        runTest(testDispatcher) {
            val cover = freemapCover()
            cover.take(10).forEach { tileStore.saveTile(FREEMAP.layer.layerKey, it, ByteArray(4), false, null) }
            tileStore.saveTile("other-layer", cover.last(), ByteArray(4), false, null)

            val actual = estimator().estimate(FREEMAP, CORRIDOR)

            actual.count shouldBe cover.size - 10L
        }
    }

    @Test
    fun `Given nothing stored - When Mapbox layers estimated - Then every pack level counts at its average size`() {
        runTest(testDispatcher) {
            listOf(OUTDOORS, STANDARD, SATELLITE, HIKING).forEach { layer ->
                val packs = mapboxPackLevels(layer).associateWith { packTiles(it.zoom).size * it.packsPerTile }

                val actual = estimator().estimate(layer, CORRIDOR)

                actual shouldBe OfflineLayerEstimate(
                    count = packs.values.sum(),
                    unit = OfflineCountUnit.PACKS,
                    sizeBytes = packs.entries.sumOf { (level, count) -> count * level.averagePackBytes },
                )
            }
        }
    }

    @Test
    fun `Given downloaded zoom 11 square - When estimated - Then the count matches Mapbox's own packs`() {
        runTest(testDispatcher) {
            val square = OfflineAreaGeometry.Rectangle(OfflineAreaBounds(south = 47.65, west = 18.82, north = 47.74, east = 18.95))
            val layers = listOf(OUTDOORS, STANDARD, SATELLITE, HIKING)

            val actual = layers.map { estimator().estimate(it, square).count }

            actual shouldBe listOf(16L, 42L, 20L, 3L)
        }
    }

    @Test
    fun `Given packs stored for an area of the same style - When Mapbox layer estimated - Then the packs it covers are left out`() {
        runTest(testDispatcher) {
            val all = estimator().estimate(OUTDOORS, CORRIDOR)
            usageReader.storedPackRequests.clear()
            usageReader.storedPacks = List(3) { MapboxStoredPack(MapTile(0, 0, 0), bytes = 1) } +
                List(3) { MapboxStoredPack(MapTile(6, 35, 22), bytes = 1) } +
                MapboxStoredPack(MapTile(11, 0, 0), bytes = 1)
            val areas = listOf(area("outdoors", listOf(OUTDOORS, HIKING)), area("both", listOf(OUTDOORS, SATELLITE)))

            val actual = estimator(areas).estimate(OUTDOORS, CORRIDOR)

            val stored = mapboxPackLevels(OUTDOORS).filter { it.zoom <= 6 }
            actual.count shouldBe all.count - 6
            actual.sizeBytes shouldBe all.sizeBytes - stored.sumOf { it.packsPerTile * it.averagePackBytes }
            usageReader.storedPackRequests.single() shouldBe listOf("outdoors")
        }
    }

    @Test
    fun `Given areas with the vector overlay - When it is estimated - Then its packs in their tileset regions are left out`() {
        runTest(testDispatcher) {
            val all = estimator().estimate(HIKING, CORRIDOR)
            usageReader.storedPackRequests.clear()
            usageReader.storedPacks = listOf(MapboxStoredPack(MapTile(0, 0, 0), bytes = 1))
            val areas = listOf(area("hiking", listOf(SATELLITE, HIKING)), area("outdoors", listOf(OUTDOORS)))

            val actual = estimator(areas).estimate(HIKING, CORRIDOR)

            actual.count shouldBe all.count - 1
            usageReader.storedPackRequests.single() shouldBe listOf(HIKING.regionId("hiking"))
        }
    }

    @Test
    fun `Given every pack stored - When Mapbox layer estimated - Then nothing is left to download`() {
        runTest(testDispatcher) {
            usageReader.storedPacks = mapboxPackLevels(OUTDOORS).flatMap { level ->
                packTiles(level.zoom).flatMap { tile -> List(level.packsPerTile.toInt()) { MapboxStoredPack(tile, bytes = 1) } }
            }

            val actual = estimator(listOf(area("outdoors", listOf(OUTDOORS)))).estimate(OUTDOORS, CORRIDOR)

            actual shouldBe OfflineLayerEstimate(count = 0, unit = OfflineCountUnit.PACKS, sizeBytes = 0)
        }
    }

    @Test
    fun `Given unreadable tile store - When Mapbox layer estimated - Then every pack counts`() {
        runTest(testDispatcher) {
            val all = estimator().estimate(OUTDOORS, CORRIDOR)
            usageReader.failure = IllegalStateException("schema")

            val actual = estimator(listOf(area("outdoors", listOf(OUTDOORS)))).estimate(OUTDOORS, CORRIDOR)

            actual shouldBe all
        }
    }

    private fun packTiles(zoom: Int): Set<MapTile> = offlineTileCover(CORRIDOR, 13..13).mapTo(mutableSetOf()) { it.parent(13 - zoom) }

    private fun estimator(
        areas: List<OfflineArea> = emptyList(),
    ) = DefaultOfflineSizeEstimator(tileStore, usageReader, flowOf(areas), testDispatcher)

    private fun area(id: String, layers: List<OfflineLayer>) =
        OfflineArea(
            id = id,
            kind = OfflineAreaKind.GPX,
            sourceReference = id,
            name = id,
            corridorRadius = RADIUS,
            layers = layers,
            status = OfflineAreaStatus.COMPLETE,
            createdAt = Instant.fromEpochMilliseconds(0),
        )

    private fun freemapCover() = corridorTileCover(PATH, RADIUS, maxOf(OFFLINE_MIN_ZOOM, FREEMAP.layer.minZoom)..FREEMAP.layer.maxZoom).toList()

    private companion object {
        val PATH = listOf(Location(47.72, 18.89), Location(47.73, 18.91))
        val RADIUS = 1.5.kilometers
        val CORRIDOR = OfflineAreaGeometry.Corridor(PATH, RADIUS)
        val FREEMAP = OfflineLayer.Raster(requireNotNull(OverlayLayer.FREEMAP_HIKING.toOfflineRasterLayer()))
        val HIKING = OfflineLayer.MapboxTileset(OverlayLayer.TURISTAUTAK)
        val OUTDOORS = OfflineLayer.MapboxStyle(BaseLayer.OUTDOORS)
        val STANDARD = OfflineLayer.MapboxStyle(BaseLayer.CITY)
        val SATELLITE = OfflineLayer.MapboxStyle(BaseLayer.SATELLITE)
    }
}
