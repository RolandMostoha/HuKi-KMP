package hu.mostoha.mobile.kmp.huki.features.main

import hu.mostoha.mobile.kmp.huki.model.domain.MapTileScale

sealed interface MapScaleUiEvents : MainUiEvents {
    data object MapLabelScaleClicked : MapScaleUiEvents
    data class MapLabelScaleChanged(val factor: Float) : MapScaleUiEvents
    data class MapLabelScaleCommitted(val factor: Float) : MapScaleUiEvents
    data class MapTileScaleSelected(val tileScale: MapTileScale) : MapScaleUiEvents
}
