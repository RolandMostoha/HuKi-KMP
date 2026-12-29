package hu.mostoha.mobile.kmp.huki.features.main

import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale

sealed interface MapScaleUiEvents : MainUiEvents {
    data object MapLabelScaleClicked : MapScaleUiEvents
    data object HikingLayerSettingsClicked : MapScaleUiEvents
    data class MapLabelScaleChanged(val factor: Float) : MapScaleUiEvents
    data class MapLabelScaleCommitted(val factor: Float) : MapScaleUiEvents
    data class MapTileScaleSelected(val tileScale: MapTileScale) : MapScaleUiEvents
    data class HikingLineWidthChanged(val factor: Float) : MapScaleUiEvents
    data class HikingLineWidthCommitted(val factor: Float) : MapScaleUiEvents
    data class HikingSignScaleChanged(val factor: Float) : MapScaleUiEvents
    data class HikingSignScaleCommitted(val factor: Float) : MapScaleUiEvents
    data class HikingColorByJelChanged(val enabled: Boolean) : MapScaleUiEvents
    data class HikingMtbRoutesChanged(val visible: Boolean) : MapScaleUiEvents
}
