package hu.mostoha.mobile.kmp.huki.ui.features.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.mapbox.bindgen.Value
import com.mapbox.maps.MapboxMap
import com.mapbox.maps.StyleDataLoadedType
import com.mapbox.maps.extension.compose.MapEffect
import com.mapbox.maps.extension.compose.MapboxMapComposable
import hu.mostoha.mobile.kmp.huki.theme.OutdoorsDarkStyle
import kotlinx.coroutines.awaitCancellation

@Composable
@MapboxMapComposable
fun OutdoorsDarkStyleEffect(isActive: Boolean) {
    val recoloredLayers = remember { RecoloredLayers() }
    MapEffect(isActive) { mapView ->
        val mapboxMap = mapView.mapboxMap
        // A theme change keeps the Outdoors style loaded (only its colour theme changes), so it recolors right away
        if (mapboxMap.isStyleLoaded()) {
            recoloredLayers.sync(mapboxMap, isActive)
        }
        // The style's layers exist from its STYLE data, recoloring there avoids a frame of the LUT-only colours
        val styleDataLoaded = mapboxMap.subscribeStyleDataLoaded { event ->
            if (event.type == StyleDataLoadedType.STYLE) {
                recoloredLayers.clear()
                recoloredLayers.sync(mapboxMap, isActive)
            }
        }
        val styleLoaded = mapboxMap.subscribeStyleLoaded {
            recoloredLayers.sync(mapboxMap, isActive)
        }
        try {
            awaitCancellation()
        } finally {
            styleDataLoaded.cancel()
            styleLoaded.cancel()
        }
    }
}

/**
 * Keeps the original values it replaced, so leaving dark mode without a style reload restores them.
 */
private class RecoloredLayers {
    private var originals: Map<Pair<String, String>, String>? = null

    fun clear() {
        originals = null
    }

    fun sync(map: MapboxMap, isActive: Boolean) {
        val replaced = originals
        when {
            // An empty pass ran on another style, so the next style load retries it
            isActive && replaced == null -> originals = map.recolorOutdoorsDark().ifEmpty { null }
            !isActive && replaced != null -> {
                replaced.forEach { (key, json) -> map.setLayerPropertyJson(key.first, key.second, json) }
                originals = null
            }
        }
    }
}

private fun MapboxMap.recolorOutdoorsDark(): Map<Pair<String, String>, String> =
    buildMap {
        styleLayers
            .filter { OutdoorsDarkStyle.isRecolored(it.id) }
            .forEach { layer ->
                OutdoorsDarkStyle.colorProperties(layer.type).forEach { property ->
                    val original = getStyleLayerProperty(layer.id, property).value.toJson()
                    val recolored = OutdoorsDarkStyle.recolor(layer.id, original)
                    if (recolored != null && setLayerPropertyJson(layer.id, property, recolored)) {
                        put(layer.id to property, original)
                    }
                }
            }
    }

private fun MapboxMap.setLayerPropertyJson(layerId: String, property: String, json: String): Boolean {
    val value = Value.fromJson(json).value ?: return false
    return !setStyleLayerProperty(layerId, property, value).isError
}
