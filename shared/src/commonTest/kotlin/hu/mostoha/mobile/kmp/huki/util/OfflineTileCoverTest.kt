package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import org.maplibre.spatialk.units.extensions.meters
import kotlin.test.Test

class OfflineTileCoverTest {

    @Test
    fun `Given location and zoom - When toMapTile - Then it returns the Web Mercator tile`() {
        tileTestCases().forEach { testCase ->
            val actual = testCase.location.toMapTile(testCase.zoom)

            actual shouldBe testCase.result
        }
    }

    @Test
    fun `Given tile - When parent - Then it returns the containing tile levels lower`() {
        val tile = MapTile(z = 17, x = 72416, y = 45715)

        val actual = tile.parent(levels = 2)

        actual shouldBe MapTile(z = 15, x = 18104, y = 11428)
    }

    @Test
    fun `Given bounds within one tile - When rectangleTileCover - Then it returns that tile and its parents`() {
        val bounds = OfflineAreaBounds(south = 47.700, west = 18.900, north = 47.701, east = 18.901)

        val actual = rectangleTileCover(bounds, zoomRange = 12..13)

        actual shouldBe setOf(
            Location(47.7005, 18.9005).toMapTile(12),
            Location(47.7005, 18.9005).toMapTile(13),
        )
    }

    @Test
    fun `Given bounds - When rectangleTileCover - Then every zoom covers the tiles between its corners`() {
        val bounds = OfflineAreaBounds(south = 47.65, west = 18.85, north = 47.75, east = 19.00)
        val northWest = Location(bounds.north, bounds.west).toMapTile(14)
        val southEast = Location(bounds.south, bounds.east).toMapTile(14)

        val actual = rectangleTileCover(bounds, zoomRange = 14..14)

        actual.size shouldBe (southEast.x - northWest.x + 1) * (southEast.y - northWest.y + 1)
        actual shouldContain northWest
        actual shouldContain southEast
        actual shouldNotContain MapTile(z = 14, x = southEast.x + 1, y = southEast.y)
    }

    @Test
    fun `Given empty path - When corridorTileCover - Then it returns no tiles`() {
        val path = emptyList<Location>()

        val actual = corridorTileCover(path, radius = 100.meters, zoomRange = 8..17)

        actual shouldBe emptySet()
    }

    @Test
    fun `Given point in the middle of a tile with tiny radius - When corridorTileCover - Then it returns the tile and its parents`() {
        val path = listOf(TILE_CENTER)

        val actual = corridorTileCover(path, radius = 1.meters, zoomRange = 15..17)

        actual shouldBe setOf(TILE, TILE.parent(1), TILE.parent(2))
    }

    @Test
    fun `Given point 50 m from the tile edge - When the radius reaches past the edge - Then the neighbour tile is included`() {
        val path = listOf(NEAR_WEST_EDGE)

        val actual = corridorTileCover(path, radius = 100.meters, zoomRange = 17..17)

        actual shouldContain WEST_NEIGHBOUR
    }

    @Test
    fun `Given point 50 m from the tile edge - When the radius ends before the edge - Then the neighbour tile is excluded`() {
        val path = listOf(NEAR_WEST_EDGE)

        val actual = corridorTileCover(path, radius = 30.meters, zoomRange = 17..17)

        actual shouldNotContain WEST_NEIGHBOUR
    }

    @Test
    fun `Given long segment - When corridorTileCover - Then tiles between the two track points are covered`() {
        val start = Location(latitude = 47.70, longitude = 18.85)
        val end = Location(latitude = 47.70, longitude = 18.95)
        val path = listOf(start, end)

        val actual = corridorTileCover(path, radius = 50.meters, zoomRange = 17..17)

        actual shouldContain Location(latitude = 47.70, longitude = 18.90).toMapTile(17)
    }

    @Test
    fun `Given corridor - When corridorTileCover - Then every lower zoom tile is a parent of a highest zoom tile`() {
        val path = listOf(Location(47.70, 18.85), Location(47.75, 18.95))

        val actual = corridorTileCover(path, radius = 500.meters, zoomRange = 10..16)

        val highest = actual.filter { it.z == 16 }
        (10..15).forEach { zoom ->
            actual.filter { it.z == zoom }.toSet() shouldBe highest.map { it.parent(16 - zoom) }.toSet()
        }
    }

    private data class TileTestCase(
        val location: Location,
        val zoom: Int,
        val result: MapTile,
    )

    companion object {
        private val TILE = MapTile(z = 17, x = 72416, y = 45715)
        private val WEST_NEIGHBOUR = MapTile(z = 17, x = 72415, y = 45715)
        private val TILE_CENTER = Location(latitude = 47.718077, longitude = 18.897858)
        private val NEAR_WEST_EDGE = Location(latitude = 47.718077, longitude = 18.896484 + 0.000668)

        private fun tileTestCases() =
            listOf(
                TileTestCase(Location(latitude = 0.0, longitude = 0.0), zoom = 0, result = MapTile(0, 0, 0)),
                TileTestCase(Location(latitude = 47.4979, longitude = 19.0402), zoom = 10, result = MapTile(10, 566, 358)),
                TileTestCase(Location(latitude = 47.7180, longitude = 18.8990), zoom = 15, result = MapTile(15, 18104, 11428)),
                TileTestCase(Location(latitude = 47.7180, longitude = 18.8990), zoom = 17, result = MapTile(17, 72416, 45715)),
                TileTestCase(Location(latitude = 89.0, longitude = 180.0), zoom = 2, result = MapTile(2, 3, 0)),
            )
    }
}
