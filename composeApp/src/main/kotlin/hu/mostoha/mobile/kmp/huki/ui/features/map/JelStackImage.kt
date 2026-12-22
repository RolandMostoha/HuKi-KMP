package hu.mostoha.mobile.kmp.huki.ui.features.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import hu.mostoha.mobile.kmp.huki.model.domain.JelSymbol
import hu.mostoha.mobile.kmp.huki.theme.HikingVectorStyle
import hu.mostoha.mobile.kmp.huki.theme.OutdoorsDarkImageGrading
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The jel icons of one way stacked top to bottom, in device pixels. [preGraded] paints them for the dark Outdoors
 * colour theme, which grades them back.
 */
fun drawJelStack(context: Context, jels: List<String>, preGraded: Boolean): Bitmap {
    val density = context.resources.displayMetrics.density
    val iconWidth = (HikingVectorStyle.JEL_ICON_WIDTH * density).roundToInt()
    val iconHeight = (HikingVectorStyle.JEL_ICON_HEIGHT * density).roundToInt()
    val border = max(1, (HikingVectorStyle.JEL_ICON_BORDER * density).roundToInt())
    val step = iconHeight - border
    val bitmap = createBitmap(iconWidth, step * (jels.size - 1) + iconHeight)
    val canvas = Canvas(bitmap)
    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = border.toFloat()
    }
    jels.forEachIndexed { index, jel ->
        val top = index * step
        val drawable = JelSymbol.fromOsmValue(jel)?.let { ContextCompat.getDrawable(context, it.icon.drawableResId) }
        if (drawable != null) {
            drawable.setBounds(0, top, iconWidth, top + iconHeight)
            drawable.draw(canvas)
        } else {
            drawUnknownJel(canvas, jel, top, iconWidth, iconHeight)
        }
        val inset = border / 2f
        canvas.drawRect(inset, top + inset, iconWidth - inset, top + iconHeight - inset, borderPaint)
    }
    if (preGraded) preGrade(bitmap)
    return bitmap
}

private fun preGrade(bitmap: Bitmap) {
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    // Flat sign colours repeat across the image, only anti-aliased edges differ
    val graded = HashMap<Int, Int>()
    for (index in pixels.indices) {
        pixels[index] = graded.getOrPut(pixels[index]) { OutdoorsDarkImageGrading.preGrade(pixels[index]) }
    }
    bitmap.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
}

private fun drawUnknownJel(
    canvas: Canvas,
    jel: String,
    top: Int,
    width: Int,
    height: Int,
) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = Color.WHITE
    canvas.drawRect(0f, top.toFloat(), width.toFloat(), (top + height).toFloat(), paint)
    paint.color = HikingVectorStyle.unknownJelColor(jel).toInt()
    val radius = (height * HikingVectorStyle.UNKNOWN_JEL_DOT_RATIO).toFloat()
    canvas.drawCircle(width / 2f, top + height / 2f, radius, paint)
}
