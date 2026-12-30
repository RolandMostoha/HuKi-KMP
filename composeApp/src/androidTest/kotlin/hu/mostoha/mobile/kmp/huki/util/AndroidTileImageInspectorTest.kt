package hu.mostoha.mobile.kmp.huki.util

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.SmallTest
import io.kotest.matchers.shouldBe
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
@SmallTest
class AndroidTileImageInspectorTest {

    private val inspector = AndroidTileImageInspector()

    @Test
    fun givenFullyTransparentPng_whenInspecting_thenItIsTransparent() {
        val bytes = tile(Bitmap.CompressFormat.PNG) {}

        inspector.isTransparent(bytes) shouldBe true
    }

    @Test
    fun givenPngWithOneVisiblePixel_whenInspecting_thenItIsNotTransparent() {
        val bytes = tile(Bitmap.CompressFormat.PNG) { it.setPixel(128, 128, Color.RED) }

        inspector.isTransparent(bytes) shouldBe false
    }

    @Test
    fun givenOpaqueJpeg_whenInspecting_thenItIsNotTransparent() {
        val bytes = tile(Bitmap.CompressFormat.JPEG) { it.eraseColor(Color.WHITE) }

        inspector.isTransparent(bytes) shouldBe false
    }

    @Test
    fun givenBytesThatAreNoImage_whenInspecting_thenItIsNotTransparent() {
        inspector.isTransparent(byteArrayOf(1, 2, 3)) shouldBe false
    }

    private fun tile(format: Bitmap.CompressFormat, draw: (Bitmap) -> Unit): ByteArray {
        val bitmap = Bitmap.createBitmap(TILE_SIZE, TILE_SIZE, Bitmap.Config.ARGB_8888)
        draw(bitmap)
        return ByteArrayOutputStream().use { stream ->
            bitmap.compress(format, QUALITY, stream)
            stream.toByteArray()
        }
    }

    companion object {
        private const val TILE_SIZE = 256
        private const val QUALITY = 100
    }
}
