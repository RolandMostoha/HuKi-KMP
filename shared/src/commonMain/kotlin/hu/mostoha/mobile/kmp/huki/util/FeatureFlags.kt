package hu.mostoha.mobile.kmp.huki.util

import hu.mostoha.mobile.kmp.huki.model.domain.RoutingMode

object FeatureFlags {
    /**
     * Debug only flags.
     */
    const val DEBUG_ALWAYS_SHOW_WHATSNEW = false
    const val DEBUG_ENABLE_ANALYTICS = false
    const val DEBUG_ENABLE_CRASHLYTICS = false
    val DEBUG_ROUTING_MODE = RoutingMode.AUTO

    /**
     * Hidden until the map scale bar is tapped.
     */
    val DEBUG_CAMERA_PANEL_ENABLED: Boolean
        get() = isDebugBuild
}
