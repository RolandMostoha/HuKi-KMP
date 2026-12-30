package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.MapTile
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineRasterLayer

/**
 * Finds the downloadable layer and tile of a tile URL. Templates must keep the `{z}/{x}/{y}` order.
 */
class OfflineTileUrlMatcher(layers: List<OfflineRasterLayer> = downloadableRasterLayers()) {
    private val templates: List<Template> = layers.flatMap { layer ->
        layer.tiles.map { url ->
            Template(
                layerKey = layer.layerKey,
                prefix = url.substringBefore("{z}"),
                suffix = url.substringAfter("{y}"),
            )
        }
    }

    fun match(url: String): Pair<String, MapTile>? {
        val path = url.substringBefore('?')
        val template = templates.firstOrNull { path.startsWith(it.prefix) && path.endsWith(it.suffix) } ?: return null
        val parts = path.substring(template.prefix.length, path.length - template.suffix.length).split('/')
        if (parts.size != TILE_PARTS) return null
        val (z, x, y) = parts.map { it.toIntOrNull() ?: return null }
        return template.layerKey to MapTile(z, x, y)
    }

    private class Template(
        val layerKey: String,
        val prefix: String,
        val suffix: String,
    )

    private companion object {
        const val TILE_PARTS = 3
    }
}
