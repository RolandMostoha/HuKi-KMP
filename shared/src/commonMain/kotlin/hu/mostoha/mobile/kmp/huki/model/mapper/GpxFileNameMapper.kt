package hu.mostoha.mobile.kmp.huki.model.mapper

private const val GPX_EXTENSION = ".gpx"
private const val MAX_BASE_NAME_LENGTH = 100
private val ILLEGAL_FILE_NAME_CHARS = charArrayOf('/', '\\', ':', '*', '?', '"', '<', '>', '|', '…')

fun String.toSanitizedFileName(): String =
    filterNot { it in ILLEGAL_FILE_NAME_CHARS || it.isISOControl() }.trim()

fun String.toGpxBaseName(): String =
    if (endsWith(GPX_EXTENSION, ignoreCase = true)) dropLast(GPX_EXTENSION.length) else this

/**
 * Maps a name typed by the user to a sandbox file name, or `null` when nothing usable is left. A leading dot is
 * dropped so the file never turns hidden.
 */
fun String.toGpxFileName(): String? =
    trim()
        .toGpxBaseName()
        .toSanitizedFileName()
        .trimStart('.')
        .take(MAX_BASE_NAME_LENGTH)
        .trim()
        .ifEmpty { null }
        ?.let { "$it$GPX_EXTENSION" }
