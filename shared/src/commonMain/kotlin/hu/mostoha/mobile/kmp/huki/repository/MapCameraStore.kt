package hu.mostoha.mobile.kmp.huki.repository

import hu.mostoha.mobile.kmp.huki.model.domain.CameraPosition
import kotlinx.coroutines.flow.StateFlow

/**
 * Stores the current map camera position, so it can be read by other screens.
 */
interface MapCameraStore {

    val cameraPosition: CameraPosition

    val cameraPositions: StateFlow<CameraPosition>

    fun update(cameraPosition: CameraPosition)
}
