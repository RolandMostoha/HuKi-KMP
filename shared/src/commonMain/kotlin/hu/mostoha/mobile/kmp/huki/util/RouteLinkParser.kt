package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.RouteLink
import hu.mostoha.mobile.kmp.huki.model.domain.RouteLinkStop
import io.ktor.http.URLDecodeException
import io.ktor.http.decodeURLQueryComponent

/**
 * Reads `https://huki.hu/route?v=1&name=…&s=Name@lat,lon&s=Name&loop=1` links, also from shared text.
 *
 * A link ends at the first whitespace, its values are percent-encoded as the schema requires.
 */
object RouteLinkParser {
    private const val SUPPORTED_VERSION = "1"
    private const val PARAM_VERSION = "v"
    private const val PARAM_NAME = "name"
    private const val PARAM_STOP = "s"
    private const val PARAM_LOOP = "loop"
    private const val MAX_LATITUDE = 90.0
    private const val MAX_LONGITUDE = 180.0

    private val LOOP_VALUES = setOf("1", "true")

    /**
     * Zero-width characters chat apps put into long links to let them wrap, they come along when the text is copied.
     */
    private val INVISIBLE_CHARACTERS = Regex("[\u200B\u200C\u200D\u2060\uFEFF\uFFFC]")

    /**
     * Stops at `]`, so a Markdown link with the URL as its own text (`[url](url)`) yields one link, not both glued.
     */
    private val LINK = Regex("""(?i)https?://(www\.)?huki\.hu/route/?\?[^\s\]<>"]+""")
    private val NAMED_STOP = Regex("""^(.*?)\s*@\s*(-?\d+(?:\.\d+)?)\s*,\s*(-?\d+(?:\.\d+)?)\s*$""")
    private val COORDINATE_STOP = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*,\s*(-?\d+(?:\.\d+)?)\s*$""")

    fun parse(text: String): RouteLink? =
        LINK.findAll(text.replace(INVISIBLE_CHARACTERS, ""))
            .map { it.value.trimLinkEnd() }
            .firstNotNullOfOrNull(::parseLink)

    private fun parseLink(link: String): RouteLink? {
        val params = link.substringAfter('?').substringBefore('#')
            .split('&')
            .filter { it.isNotEmpty() }
            .map { param ->
                val key = param.substringBefore('=').decode().trim().lowercase()
                key to param.substringAfter('=', "").decode()
            }
        val version = params.firstValue(PARAM_VERSION)?.trim()
        if (version != null && version != SUPPORTED_VERSION) return null

        val stops = params.filter { it.first == PARAM_STOP }.mapNotNull { parseStop(it.second) }
        if (stops.size < RoutePlanConstants.MIN_WAYPOINT_COUNT) return null

        return RouteLink(
            name = params.firstValue(PARAM_NAME)?.trim()?.ifEmpty { null },
            stops = stops,
            isLoop = params.firstValue(PARAM_LOOP)?.trim()?.lowercase() in LOOP_VALUES,
        )
    }

    private fun parseStop(value: String): RouteLinkStop? {
        COORDINATE_STOP.find(value)?.let { match ->
            val location = toLocation(match.groupValues[1], match.groupValues[2]) ?: return null
            return RouteLinkStop(name = null, location = location)
        }
        val namedMatch = NAMED_STOP.find(value)
        val name = (namedMatch?.groupValues?.get(1) ?: value).trim().ifEmpty { null }
        val location = namedMatch?.let { toLocation(it.groupValues[2], it.groupValues[3]) }
        return if (name == null && location == null) null else RouteLinkStop(name, location)
    }

    private fun List<Pair<String, String>>.firstValue(key: String): String? = firstOrNull { it.first == key }?.second

    private fun String.decode(): String =
        try {
            decodeURLQueryComponent(plusIsSpace = true)
        } catch (_: URLDecodeException) {
            this
        }

    private fun String.trimLinkEnd(): String {
        val trimmed = trimEnd('.', ',', '>', '"', '\'', '*', '`')
        val hasUnbalancedParenthesis =
            trimmed.endsWith(')') && trimmed.count { it == ')' } > trimmed.count { it == '(' }
        return if (hasUnbalancedParenthesis) trimmed.dropLast(1) else trimmed
    }

    private fun toLocation(latitudeText: String, longitudeText: String): Location? {
        val latitude = latitudeText.toDoubleOrNull() ?: return null
        val longitude = longitudeText.toDoubleOrNull() ?: return null
        val isInRange = latitude in -MAX_LATITUDE..MAX_LATITUDE && longitude in -MAX_LONGITUDE..MAX_LONGITUDE
        val isNullIsland = latitude == 0.0 && longitude == 0.0
        return if (isInRange && !isNullIsland) Location(latitude, longitude) else null
    }
}
