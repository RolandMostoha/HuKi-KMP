package hu.mostoha.mobile.kmp.huki.theme

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Recolours the Outdoors layers the dark LUT alone leaves unreadable: water labels and roads are lighter than what
 * they sit on, and the hillshade shadow is near-black ink, so the LUT turns them dark-on-dark or inverts the relief.
 * Each paint *grades into* its target colour: regenerate them with `generate_dark_map_lut.py --outdoors-paints`.
 */
object OutdoorsDarkStyle {

    private val roadLayerPrefixes = listOf("road-", "bridge-", "tunnel-", "turning-feature")
    private val waterLabelLayerIds = setOf(
        "water-line-label",
        "water-point-label",
        "waterway-label",
        "ferry-aerialway-label",
    )
    private const val HILLSHADE_LAYER_ID = "hillshade"
    private const val SYMBOL_LAYER_TYPE = "symbol"

    private const val ROAD_FILL = "#86899c"
    private const val ROAD_FILL_MINOR = "#939d9e"
    private const val ROAD_CASING = "#fffdfd"
    private const val MOTORWAY = "#e89160"
    private const val TRUNK = "#e9c761"
    private const val PATH_CASING = "#666d7d"
    private const val RAIL = "#5a606e"
    private const val RAIL_LOW_ZOOM = "#8c9c77"
    private const val WATER_LABEL = "#004784"
    private const val HILLSHADE_SHADOW = "#fffdfd"
    private const val HILLSHADE_HIGHLIGHT = "#424d60"

    private const val HILLSHADE_SHADOW_ALPHA_SCALE = 3.0
    private const val HILLSHADE_HIGHLIGHT_ALPHA_SCALE = 1.5

    private val roadColors = listOf(
        ColorOverride("hsl(0, 0%, 95%)", ROAD_FILL),
        ColorOverride("hsl(60, 22%, 80%)", ROAD_FILL_MINOR),
        ColorOverride("hsl(60, 32%, 90%)", ROAD_FILL_MINOR),
        ColorOverride("hsl(60, 10%, 70%)", ROAD_CASING),
        ColorOverride("hsl(60, 3%, 57%)", ROAD_CASING),
        ColorOverride("hsl(60, 10%, 82%)", ROAD_CASING),
        ColorOverride("hsl(15, 100%, 75%)", MOTORWAY),
        ColorOverride("hsl(15, 88%, 69%)", MOTORWAY),
        ColorOverride("hsl(35, 89%, 75%)", TRUNK),
        ColorOverride("hsl(35, 81%, 59%)", TRUNK),
        ColorOverride("hsl(60, 1%, 64%)", PATH_CASING),
        ColorOverride("hsl(60, 0%, 56%)", RAIL),
        ColorOverride("hsl(75, 25%, 68%)", RAIL_LOW_ZOOM),
    )
    private val waterLabelColors = listOf(
        ColorOverride("hsl(205, 43%, 90%)", WATER_LABEL),
        ColorOverride("hsl(205, 71%, 90%)", WATER_LABEL),
        ColorOverride("hsl(205, 43%, 100%)", WATER_LABEL),
    )
    private val hillshadeColors = listOf(
        ColorOverride("hsl(66, 38%, 17%)", HILLSHADE_SHADOW, HILLSHADE_SHADOW_ALPHA_SCALE),
        ColorOverride("hsl(60, 20%, 95%)", HILLSHADE_HIGHLIGHT, HILLSHADE_HIGHLIGHT_ALPHA_SCALE),
    )

    fun isRecolored(layerId: String): Boolean = colorsFor(layerId).isNotEmpty()

    fun colorProperties(layerType: String): List<String> =
        when (layerType) {
            "line" -> listOf("line-color")
            "fill" -> listOf("fill-color", "fill-outline-color")
            "circle" -> listOf("circle-color", "circle-stroke-color")
            SYMBOL_LAYER_TYPE -> listOf("text-color")
            else -> emptyList()
        }

    /**
     * Returns the layer property's value JSON with its known Outdoors colours swapped, or `null` when none matched.
     */
    fun recolor(layerId: String, valueJson: String): String? {
        val colors = colorsFor(layerId).ifEmpty { return null }
        val value = runCatching { Json.parseToJsonElement(valueJson) }.getOrNull() ?: return null
        val recolored = value.recolor(colors)

        return recolored.takeIf { it != value }?.toString()
    }

    private fun colorsFor(layerId: String): List<ColorOverride> =
        when {
            layerId == HILLSHADE_LAYER_ID -> hillshadeColors
            layerId in waterLabelLayerIds -> waterLabelColors
            roadLayerPrefixes.any(layerId::startsWith) -> roadColors
            else -> emptyList()
        }
}

private class ColorOverride(
    source: String,
    paint: String,
    val alphaScale: Double = 1.0,
) {
    val source: StyleColor = requireNotNull(StyleColor.parse(source))
    val paint: StyleColor = requireNotNull(StyleColor.parse(paint))
}

private fun JsonElement.recolor(colors: List<ColorOverride>): JsonElement =
    when (this) {
        is JsonPrimitive -> {
            val color = if (isString) StyleColor.parse(content) else null
            color?.let { colors.match(it) }?.let { JsonPrimitive(it.toCss()) } ?: this
        }
        is JsonArray -> {
            val color = StyleColor.fromRgbaExpression(this)
            if (color != null) {
                colors.match(color)?.toRgbaExpression() ?: this
            } else {
                JsonArray(map { it.recolor(colors) })
            }
        }
        is JsonObject -> JsonObject(mapValues { (_, value) -> value.recolor(colors) })
    }

private fun List<ColorOverride>.match(color: StyleColor): StyleColor? =
    firstOrNull { it.source.isSameRgb(color) }?.let { override ->
        override.paint.copy(alpha = (color.alpha * override.alphaScale).coerceAtMost(1.0))
    }

/**
 * A style colour with 0–255 channels, read back from Mapbox as a CSS string or an `["rgba", r, g, b, a]` literal.
 */
private data class StyleColor(
    val red: Double,
    val green: Double,
    val blue: Double,
    val alpha: Double,
) {

    fun isSameRgb(other: StyleColor): Boolean =
        abs(red - other.red) <= RGB_TOLERANCE &&
            abs(green - other.green) <= RGB_TOLERANCE &&
            abs(blue - other.blue) <= RGB_TOLERANCE

    fun toCss(): String =
        "rgba(${red.roundToInt()}, ${green.roundToInt()}, ${blue.roundToInt()}, ${alpha.toCssAlpha()})"

    fun toRgbaExpression(): JsonArray =
        JsonArray(
            listOf(
                JsonPrimitive("rgba"),
                JsonPrimitive(red.roundToInt()),
                JsonPrimitive(green.roundToInt()),
                JsonPrimitive(blue.roundToInt()),
                JsonPrimitive(alpha),
            ),
        )

    companion object {
        /**
         * Mapbox stores colours premultiplied as floats, so a read-back channel can drift by a fraction.
         */
        private const val RGB_TOLERANCE = 1.5
        private const val MAX_CHANNEL = 255.0
        private val functionPattern = Regex("""^(rgba?|hsla?)\(([^)]*)\)$""")

        @Suppress("MagicNumber")
        fun parse(css: String): StyleColor? {
            val value = css.trim().lowercase()
            if (value.startsWith("#")) return parseHex(value)
            val match = functionPattern.matchEntire(value) ?: return null
            val args = match.groupValues[2].split(",").map {
                it.trim().removeSuffix("%").toDoubleOrNull() ?: return null
            }
            val alpha = args.getOrElse(3) { 1.0 }

            return when {
                args.size < 3 -> null
                match.groupValues[1].startsWith("rgb") -> StyleColor(args[0], args[1], args[2], alpha)
                else -> fromHsl(args[0], args[1] / 100, args[2] / 100, alpha)
            }
        }

        @Suppress("MagicNumber")
        fun fromRgbaExpression(array: JsonArray): StyleColor? {
            if (array.size != 5 || (array[0] as? JsonPrimitive)?.content != "rgba") return null
            val channels = array.drop(1).map { (it as? JsonPrimitive)?.doubleOrNull ?: return null }

            return StyleColor(channels[0], channels[1], channels[2], channels[3])
        }

        private fun parseHex(value: String): StyleColor? {
            val hex = value.removePrefix("#").takeIf { it.length == 6 } ?: return null
            val channels = (0..2).map { hex.substring(it * 2, it * 2 + 2).toIntOrNull(16)?.toDouble() ?: return null }

            return StyleColor(channels[0], channels[1], channels[2], 1.0)
        }

        @Suppress("MagicNumber")
        private fun fromHsl(
            hue: Double,
            saturation: Double,
            lightness: Double,
            alpha: Double,
        ): StyleColor {
            val chroma = (1 - abs(2 * lightness - 1)) * saturation
            val sector = (hue % 360 + 360) % 360 / 60
            val x = chroma * (1 - abs(sector % 2 - 1))
            val (r, g, b) = when (sector.toInt()) {
                0 -> Triple(chroma, x, 0.0)
                1 -> Triple(x, chroma, 0.0)
                2 -> Triple(0.0, chroma, x)
                3 -> Triple(0.0, x, chroma)
                4 -> Triple(x, 0.0, chroma)
                else -> Triple(chroma, 0.0, x)
            }
            val m = lightness - chroma / 2

            return StyleColor((r + m) * MAX_CHANNEL, (g + m) * MAX_CHANNEL, (b + m) * MAX_CHANNEL, alpha)
        }

        private fun Double.toCssAlpha(): String = ((this * 1000).roundToInt() / 1000.0).toString()
    }
}
