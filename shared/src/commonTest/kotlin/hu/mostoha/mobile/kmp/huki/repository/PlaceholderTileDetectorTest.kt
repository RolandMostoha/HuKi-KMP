package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import io.kotest.matchers.shouldBe
import kotlin.test.Test

class PlaceholderTileDetectorTest {

    private val detector = PlaceholderTileDetector(threshold = 3)

    @Test
    fun `Given content repeated below the threshold - When record - Then it is no suspect`() {
        detector.record(TILES[0], IMAGE)

        val actual = detector.record(TILES[1], IMAGE.copyOf())

        actual shouldBe null
    }

    @Test
    fun `Given content repeated up to the threshold - When record - Then every tile with it is a suspect`() {
        detector.record(TILES[0], IMAGE)
        detector.record(TILES[1], OTHER_IMAGE)
        detector.record(TILES[2], IMAGE)

        val actual = detector.record(TILES[3], IMAGE)

        actual shouldBe listOf(TILES[0], TILES[2], TILES[3])
    }

    @Test
    fun `Given content marked real - When record again - Then it is no suspect`() {
        TILES.take(3).forEach { detector.record(it, IMAGE) }
        detector.markReal(IMAGE)

        val actual = detector.record(TILES[3], IMAGE)

        actual shouldBe null
    }

    companion object {
        private val IMAGE = byteArrayOf(1, 2, 3)
        private val OTHER_IMAGE = byteArrayOf(4, 5, 6)
        private val TILES = List(4) { MapTile(14, 9056 + it, 5738) }
    }
}
