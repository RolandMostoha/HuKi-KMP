package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.theme.HikingVectorStyle

/**
 * A style with only the hiking tileset, answered by the map interceptor. Offline, Mapbox needs the tileset's TileJSON
 * to draw its tiles, and only a style pack keeps it when the map cache is cleared.
 */
object HikingOfflineStyle {
    const val URL = "https://huki.hu/offline/hiking-style.json"
    const val CODE = 200

    val headers: Map<String, String> = mapOf("content-type" to "application/json")

    val json: String =
        """
        {
          "version": 8,
          "name": "HuKi hiking offline",
          "sources": {
            "${HikingVectorStyle.SOURCE_ID}": { "type": "vector", "url": "${HikingVectorStyle.TILESET_URL}" }
          },
          "layers": [
            {
              "id": "${HikingVectorStyle.LINE_LAYER_ID}",
              "type": "line",
              "source": "${HikingVectorStyle.SOURCE_ID}",
              "source-layer": "${HikingVectorStyle.TRAILS_SOURCE_LAYER}"
            }
          ]
        }
        """.trimIndent()

    fun isStyleUrl(url: String): Boolean = url.substringBefore('?') == URL
}
