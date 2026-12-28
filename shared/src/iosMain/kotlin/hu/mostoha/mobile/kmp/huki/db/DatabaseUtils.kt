package hu.mostoha.mobile.kmp.huki.db

import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSNumber
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

private const val OFFLINE_TILES_FOLDER = "offline_tiles"
private const val MAPBOX_TILE_STORE_DATABASE = ".mapbox/tile_store/metadata.db"

@OptIn(ExperimentalForeignApi::class)
fun documentDirectoryPath(): String {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(documentDirectory?.path)
}

/**
 * Application Support, not Caches: iOS may purge Caches when storage runs low. Excluded from iCloud backups, the
 * tiles can be downloaded again.
 */
@OptIn(ExperimentalForeignApi::class)
fun offlineTilesDirectoryPath(): String {
    val fileManager = NSFileManager.defaultManager
    val applicationSupport = requireNotNull(
        fileManager.URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null,
        ),
    )
    val directory = requireNotNull(
        applicationSupport.URLByAppendingPathComponent(OFFLINE_TILES_FOLDER, isDirectory = true),
    )
    fileManager.createDirectoryAtURL(directory, withIntermediateDirectories = true, attributes = null, error = null)
    directory.setResourceValue(NSNumber(bool = true), forKey = NSURLIsExcludedFromBackupKey, error = null)
    return requireNotNull(directory.path)
}

/**
 * The database of Mapbox's default tile store, `TileStore.default`.
 */
@OptIn(ExperimentalForeignApi::class)
fun mapboxTileStoreDatabasePath(): String {
    val applicationSupport = NSFileManager.defaultManager.URLForDirectory(
        directory = NSApplicationSupportDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(applicationSupport?.path) + "/$MAPBOX_TILE_STORE_DATABASE"
}
