package hu.mostoha.mobile.kmp.huki.model.domain

sealed interface IncomingLink {
    /**
     * Raw text handed over by another app: a `geo:` URI, a link, or a shared message that contains a link.
     */
    data class Text(val text: String) : IncomingLink

    /**
     * A file opened with HuKi from another app, validated as GPX on import.
     */
    data class GpxFile(val uri: String) : IncomingLink

    /**
     * The fixed `huki.hu/route-planner/import` link, the route link itself is on the clipboard. [Pending] marks the
     * launch until the clipboard can be read, [Clipboard] carries its text.
     */
    sealed interface RoutePlannerImport : IncomingLink {
        data object Pending : RoutePlannerImport

        data class Clipboard(val text: String?) : RoutePlannerImport
    }

    /**
     * The clipboard read when the user comes back from an AI assistant, which may hold the route link they copied.
     */
    data class ClipboardOnReturn(val text: String) : IncomingLink
}

sealed interface LocationLink {
    data class Coordinates(val location: Location) : LocationLink

    data class PlaceName(val name: String) : LocationLink

    /**
     * Shortened link (e.g. `maps.app.goo.gl`), only its redirect target tells the location.
     */
    data class ShortUrl(val url: String) : LocationLink
}
