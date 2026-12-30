package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer
import hu.mostoha.mobile.kmp.huki.util.OfflineTileUrlMatcher
import io.kotest.matchers.shouldBe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultStoredTileIndexTest {

    private val store = FakeOfflineTileStore()

    @Test
    fun `Given stored tile - When isStoredTileUrl - Then only its URL is stored`() {
        runTest {
            store.saveTile(LAYER.layerKey, TILE, ByteArray(1), isEmpty = false, etag = null)
            val index = index()
            runCurrent()

            index.isStoredTileUrl("https://tiles.test/14/9056/5738.png") shouldBe true
            index.isStoredTileUrl("https://tiles.test/14/9056/5739.png") shouldBe false
            index.isStoredTileUrl("https://unknown.test/14/9056/5738.png") shouldBe false
        }
    }

    @Test
    fun `Given tile stored at the offline max zoom - When isStoredTileUrl deeper - Then its children are stored`() {
        runTest {
            store.saveTile(LAYER.layerKey, MapTile(17, 72448, 45904), ByteArray(1), isEmpty = false, etag = null)
            val index = index()
            runCurrent()

            index.isStoredTileUrl("https://tiles.test/18/144897/91809.png") shouldBe true
            index.isStoredTileUrl("https://tiles.test/18/144899/91809.png") shouldBe false
        }
    }

    @Test
    fun `Given stored tile - When index loads - Then its layer gets a file URL template`() {
        runTest {
            store.saveTile(LAYER.layerKey, TILE, ByteArray(1), isEmpty = true, etag = null)
            val index = index()
            runCurrent()

            index.tileUrlTemplates.value shouldBe mapOf("test" to "file:///tiles/test/{z}/{x}/{y}")
        }
    }

    @Test
    fun `Given store change - When index reloads - Then the new tile is stored`() {
        runTest {
            val index = index()
            runCurrent()

            store.saveTile(LAYER.layerKey, TILE, ByteArray(1), isEmpty = false, etag = null)
            store.changes.emit(Unit)
            advanceTimeBy(RELOAD_INTERVAL)
            runCurrent()

            index.isStoredTileUrl("https://tiles.test/14/9056/5738.png") shouldBe true
        }
    }

    @Test
    fun `Given deleted area - When index reloads - Then its tiles and file URL template are gone`() {
        runTest {
            store.addAreaTiles(AREA_ID, LAYER.layerKey, listOf(TILE))
            store.saveTile(LAYER.layerKey, TILE, ByteArray(1), isEmpty = false, etag = null)
            val index = index()
            runCurrent()

            store.deleteArea(AREA_ID)
            store.changes.emit(Unit)
            advanceTimeBy(RELOAD_INTERVAL)
            runCurrent()

            index.isStoredTileUrl("https://tiles.test/14/9056/5738.png") shouldBe false
            index.tileUrlTemplates.value shouldBe emptyMap()
        }
    }

    private fun TestScope.index() = DefaultStoredTileIndex(store, OfflineTileUrlMatcher(listOf(LAYER)), backgroundScope)

    companion object {
        private val LAYER = OfflineRasterLayer("test", listOf("https://tiles.test/{z}/{x}/{y}.png"), 0, 18)
        private val TILE = MapTile(14, 9056, 5738)
        private val RELOAD_INTERVAL = 2.seconds
        private const val AREA_ID = "area"
    }
}
