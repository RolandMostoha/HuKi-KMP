package hu.mostoha.mobile.kmp.huki.util

/**
 * The GPX sandbox path from its origin folder, e.g. `external/track.gpx`: iOS moves the app's data container on
 * every update, so an absolute path no longer finds the area it was downloaded for.
 */
fun gpxOfflineSourceReference(fileUri: String): String = fileUri.split('/').takeLast(2).joinToString("/")
