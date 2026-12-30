package hu.mostoha.mobile.kmp.huki.util

/**
 * Runtime launch configuration, populated by the platform entry point before the first ViewModel is created.
 */
object AppLaunchConfig {
    const val ARG_SKIP_WHATS_NEW = "skipWhatsNew"
    const val ARG_IMPORT_GPX = "importGpx"
    const val ARG_SCREENSHOT_SCENE = "screenshotScene"
    const val ARG_SCREENSHOT_GPX = "screenshotGpx"

    /**
     * Debug builds only: runs the offline tile probe on launch.
     */
    const val ARG_OFFLINE_TILE_PROBE = "offlineTileProbe"

    /**
     * Debug builds only: path of a GPX the offline tile probe imports and downloads with every layer.
     */
    const val ARG_OFFLINE_TILE_PROBE_GPX = "offlineTileProbeGpx"

    /**
     * Debug builds only: id of the one layer the offline tile probe downloads, for the largest allowed area.
     */
    const val ARG_OFFLINE_TILE_PROBE_LAYER = "offlineTileProbeLayer"

    /**
     * When true, the What's New sheet is not shown on launch. Used by E2E tests to get a clean start.
     */
    var skipWhatsNew: Boolean = false

    /**
     * Path of a bundled GPX the app imports on launch.
     */
    var importGpxPath: String? = null

    /**
     * Debug builds only: opens this store screenshot scene in place of the saved session.
     */
    var screenshotScene: ScreenshotScene? = null

    /**
     * Debug builds only: path of the GPX a [screenshotScene] opens.
     */
    var screenshotGpxPath: String? = null
}
