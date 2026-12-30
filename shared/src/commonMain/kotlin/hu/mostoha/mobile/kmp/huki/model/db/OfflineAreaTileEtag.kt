package hu.mostoha.mobile.kmp.huki.model.db

/**
 * A tile of an area with the ETag of its stored copy: null when it isn't stored yet or the server sent none.
 */
data class OfflineAreaTileEtag(
    val z: Int,
    val x: Int,
    val y: Int,
    val etag: String?,
)
