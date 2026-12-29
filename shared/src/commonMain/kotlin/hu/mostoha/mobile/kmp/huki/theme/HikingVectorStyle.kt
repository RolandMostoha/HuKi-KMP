package hu.mostoha.mobile.kmp.huki.theme

/**
 * The hiking trails overlay, drawn from the HuKi-Tiles vector tileset in the look of the tt hiking layer.
 */
object HikingVectorStyle {
    const val TILESET_URL = "mapbox://roland-mostoha.huki-hiking-v1"
    const val SOURCE_ID = "hiking-vector"
    const val CASING_LAYER_ID = "hiking-vector-casing"
    const val LINE_LAYER_ID = "hiking-vector-lines"
    const val MTB_DASH_LAYER_ID = "hiking-vector-mtb-dashes"
    const val HIGHLIGHT_LAYER_ID = "hiking-vector-highlight"
    const val HIT_LAYER_ID = "hiking-vector-hit"
    const val ICONS_LAYER_ID_PREFIX = "hiking-vector-icons-"
    const val TRAILS_SOURCE_LAYER = "trails"
    const val ICONS_SOURCE_LAYER = "icons"
    const val MIN_ZOOM = 5L
    const val MAX_ZOOM = 14L

    /**
     * The tiles hold a separately spaced icon set per zoom (`z`), the last one is shown beyond it as well.
     * Zoomed out they follow tt: only blue bars at 8–9, bars and main pilgrim signs at 10, colliding signs keep the
     * lowest `rank`.
     */
    const val ICON_FIRST_ZOOM = 8L
    const val ICON_LAST_ZOOM = 18L
    val ICON_ZOOMS = ICON_FIRST_ZOOM..ICON_LAST_ZOOM
    const val ICON_LAST_ZOOM_MAX = 24L

    const val TRAIL_COLOR = 0xFFCC0000
    const val MTB_DASH_COLOR = 0xFF00DD00
    const val CASING_COLOR = 0xFFFFFFFF

    /**
     * A white casing glares on dark maps, a dark one separates the lines just as well.
     */
    const val DARK_CASING_COLOR = 0xFF1A1A1A

    /**
     * Dash and gap lengths in line widths.
     */
    const val MTB_DASH_LENGTH = 1.5

    /**
     * Jels that only mark MTB routes: a sign with nothing else is hidden together with them.
     */
    val MTB_JELS = listOf("kmtb", "pmtb", "zmtb", "smtb", "shor", "bfk")

    /**
     * Zoom to width stops, interpolated linearly.
     */
    val TRAIL_WIDTH_STOPS = listOf(5.0 to 1.0, 10.0 to 2.0, 14.0 to 4.0, 17.0 to 6.5)
    val CASING_WIDTH_STOPS = listOf(7.0 to 0.0, 10.0 to 3.5, 14.0 to 6.5, 17.0 to 9.5)

    /**
     * A zoom-driven width must be the top-level interpolation, so a width setting scales its stops instead.
     */
    fun scaledStops(stops: List<Pair<Double, Double>>, factor: Float): List<Pair<Double, Double>> =
        stops.map { (zoom, width) -> zoom to width * factor }

    /**
     * Line colours by the tiles' `colour` property, a way's top route; any other value keeps [TRAIL_COLOR].
     */
    val JEL_LINE_COLORS = mapOf(
        "blue" to 0xFF0000CC,
        "red" to 0xFFCC0000,
        "yellow" to 0xFFE6C700,
        "green" to 0xFF008000,
        "purple" to 0xFF800080,
        "black" to 0xFF000000,
    )
    const val COLOR_PROPERTY = "colour"

    /**
     * Trail properties from zoom 11: the routes of a way as a JSON list, and their ids as `;id;id;` for filtering.
     */
    const val ROUTES_PROPERTY = "routes"
    const val ROUTE_IDS_PROPERTY = "rids"

    fun routeIdToken(routeId: Long): String = ";$routeId;"

    /**
     * White in both map modes: the dark casing colour is too dim to stand out on the dark map.
     */
    const val HIGHLIGHT_COLOR = 0xFFFFFFFF
    val HIGHLIGHT_WIDTH_STOPS = listOf(10.0 to 6.5, 14.0 to 11.0, 17.0 to 15.5)

    /**
     * A wide, nearly invisible line over the trails takes the taps: Mapbox skips fully transparent layers.
     */
    const val HIT_WIDTH = 24.0
    const val HIT_OPACITY = 0.01

    /**
     * Stack images are drawn at this multiple of the screen density, so the largest sign size stays sharp.
     */
    const val JEL_STACK_IMAGE_OVERSAMPLE = 2

    const val JEL_STACK_IMAGE_PREFIX = "jel-stack:"

    /**
     * Stacks painted through [OutdoorsDarkImageGrading] for dark Outdoors, their own ids so a theme switch
     * never reuses the other variant.
     */
    const val PRE_GRADED_JEL_STACK_IMAGE_PREFIX = "jel-stack-dark:"
    private const val JEL_SEPARATOR = ";"

    /**
     * The 6:5 sign shape of the tt hiking layer, a fifth larger.
     */
    const val JEL_ICON_WIDTH = 21.6
    const val JEL_ICON_HEIGHT = 18.0

    /**
     * Drawn over the SVG's own thin border. Stacked icons overlap by one border, like on paper maps.
     */
    const val JEL_ICON_BORDER = 1.3
    const val UNKNOWN_JEL_DOT_RATIO = 0.25
    const val UNKNOWN_JEL_FALLBACK_COLOR = 0xFF444444

    /**
     * A jel the app has no icon for shows a dot in its colour, by the jel's first letter.
     */
    val UNKNOWN_JEL_COLORS = mapOf(
        'k' to 0xFF0000CC,
        'p' to 0xFFCC0000,
        'z' to 0xFF008000,
        's' to 0xFFE6C700,
        'l' to 0xFF800080,
    )

    fun unknownJelColor(jel: String): Long = UNKNOWN_JEL_COLORS[jel.firstOrNull()] ?: UNKNOWN_JEL_FALLBACK_COLOR

    /**
     * The jels of a `jel-stack:k;p` / `jel-stack-dark:k;p` style image id, top to bottom, or null for any other image.
     */
    fun jelStackRequest(imageId: String): JelStackRequest? {
        val preGraded = imageId.startsWith(PRE_GRADED_JEL_STACK_IMAGE_PREFIX)
        val prefix = if (preGraded) PRE_GRADED_JEL_STACK_IMAGE_PREFIX else JEL_STACK_IMAGE_PREFIX
        if (!imageId.startsWith(prefix)) return null
        val jels = imageId.removePrefix(prefix).split(JEL_SEPARATOR).filter { it.isNotEmpty() }
        return if (jels.isEmpty()) null else JelStackRequest(jels, preGraded)
    }
}

data class JelStackRequest(
    val jels: List<String>,
    val preGraded: Boolean,
)
