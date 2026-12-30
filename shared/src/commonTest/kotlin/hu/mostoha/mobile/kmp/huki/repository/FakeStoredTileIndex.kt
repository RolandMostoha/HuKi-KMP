package hu.mostoha.mobile.kmp.huki.repository

import kotlinx.coroutines.flow.MutableStateFlow

class FakeStoredTileIndex : StoredTileIndex {
    override val tileUrlTemplates = MutableStateFlow<Map<String, String>>(emptyMap())
    val storedTileUrls = mutableSetOf<String>()

    override fun isStoredTileUrl(url: String): Boolean = url in storedTileUrls
}
