package hu.mostoha.mobile.kmp.huki.model.domain

/**
 * A route plan handed over as a `https://huki.hu/route` link, typically written by an AI assistant.
 */
data class RouteLink(
    val name: String?,
    val stops: List<RouteLinkStop>,
    val isLoop: Boolean,
)

/**
 * A stop as the link names it, its coordinates are unverified and may be missing.
 */
data class RouteLinkStop(
    val name: String?,
    val location: Location?,
)
