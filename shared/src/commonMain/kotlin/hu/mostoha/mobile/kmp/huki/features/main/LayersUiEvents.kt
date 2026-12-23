package hu.mostoha.mobile.kmp.huki.features.main

import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer

sealed interface LayersUiEvents : MainUiEvents {
    data object LayersClicked : LayersUiEvents

    data class BaseLayerSelected(val baseLayer: BaseLayer) : LayersUiEvents

    data object HikingLayerSelected : LayersUiEvents

    data object BikeLayerSelected : LayersUiEvents

    data object FreemapLayerSelected : LayersUiEvents
}
