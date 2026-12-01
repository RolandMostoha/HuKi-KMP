package hu.mostoha.mobile.kmp.huki

import android.content.ClipboardManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import co.touchlab.kermit.Logger
import com.mapbox.maps.MapboxMap
import hu.mostoha.mobile.kmp.huki.debug.OfflineTileProbe
import hu.mostoha.mobile.kmp.huki.model.domain.IncomingLink
import hu.mostoha.mobile.kmp.huki.model.domain.ThemeMode
import hu.mostoha.mobile.kmp.huki.navigation.RootNavHost
import hu.mostoha.mobile.kmp.huki.repository.IncomingLinkStore
import hu.mostoha.mobile.kmp.huki.repository.SettingsRepository
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.features.airouteplanner.AiRouteClipboardReturnEffect
import hu.mostoha.mobile.kmp.huki.util.AiRouteClipboard
import hu.mostoha.mobile.kmp.huki.util.AppLaunchConfig
import hu.mostoha.mobile.kmp.huki.util.ScreenshotScene
import hu.mostoha.mobile.kmp.huki.util.copyTestGpxToCache
import hu.mostoha.mobile.kmp.huki.util.isDebugBuild
import hu.mostoha.mobile.kmp.huki.util.isRoutePlannerImportLink
import hu.mostoha.mobile.kmp.huki.util.toIncomingLink
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.android.ext.android.get
import org.koin.android.ext.android.inject
import org.koin.compose.koinInject
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

class MainActivity : ComponentActivity() {
    private val incomingLinkStore: IncomingLinkStore by inject()
    private var isClipboardImportPending = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        AppLaunchConfig.skipWhatsNew = intent.getBooleanExtra(AppLaunchConfig.ARG_SKIP_WHATS_NEW, false)
        if (isDebugBuild && intent.getBooleanExtra(AppLaunchConfig.ARG_IMPORT_GPX, false)) {
            AppLaunchConfig.importGpxPath = copyTestGpxToCache()
        }
        if (isDebugBuild && intent.hasExtra(AppLaunchConfig.ARG_SCREENSHOT_SCENE)) {
            AppLaunchConfig.screenshotScene =
                ScreenshotScene.fromId(intent.getIntExtra(AppLaunchConfig.ARG_SCREENSHOT_SCENE, 0))
            AppLaunchConfig.screenshotGpxPath = intent.getStringExtra(AppLaunchConfig.ARG_SCREENSHOT_GPX)
            AppLaunchConfig.skipWhatsNew = true
        }
        // A recreated activity still holds its launch intent, which was already opened
        if (savedInstanceState == null) {
            openIncomingLink(intent)
            if (isDebugBuild && intent.getBooleanExtra(AppLaunchConfig.ARG_OFFLINE_TILE_PROBE, false)) {
                runOfflineTileProbe(
                    gpxPath = intent.getStringExtra(AppLaunchConfig.ARG_OFFLINE_TILE_PROBE_GPX),
                    layerId = intent.getStringExtra(AppLaunchConfig.ARG_OFFLINE_TILE_PROBE_LAYER),
                )
            }
        } else {
            isClipboardImportPending = savedInstanceState.getBoolean(STATE_CLIPBOARD_IMPORT_PENDING)
        }

        setContent {
            val settingsRepository = koinInject<SettingsRepository>()
            val themeModes = remember(settingsRepository) { settingsRepository.settings.map { it.themeMode } }
            val themeMode by themeModes.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            HuKiTheme(themeMode = themeMode) {
                Surface(modifier = Modifier.semantics { testTagsAsResourceId = true }) {
                    RootNavHost()
                    AiRouteClipboardReturnEffect()
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_CLIPBOARD_IMPORT_PENDING, isClipboardImportPending)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openIncomingLink(intent)
    }

    /**
     * Clears Mapbox's tile cache first, so offline the map draws only what the probe stored.
     */
    private fun runOfflineTileProbe(gpxPath: String?, layerId: String?) {
        val probe = get<OfflineTileProbe>()
        ProcessLifecycleOwner.get().lifecycleScope.launch {
            Logger.i { "TileProbe: Clearing the Mapbox cache" }
            val clearError = suspendCoroutine { continuation ->
                MapboxMap.clearData { result -> continuation.resume(result.error) }
            }
            clearError?.let { Logger.w { "TileProbe: Failed to clear the Mapbox cache: $it" } }
            if (layerId != null) probe.runLargestArea(layerId) else probe.run(gpxPath)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus && isClipboardImportPending) importClipboardRouteLink()
    }

    private fun openIncomingLink(intent: Intent) {
        if (intent.isRoutePlannerImportLink()) {
            // The import reads the clip itself, a return check reading it too would open the route twice
            incomingLinkStore.clearAiRouteHandoff()
            isClipboardImportPending = true
            incomingLinkStore.push(IncomingLink.RoutePlannerImport.Pending)
            if (hasWindowFocus()) importClipboardRouteLink()
        } else {
            intent.toIncomingLink()?.let(incomingLinkStore::push)
        }
    }

    /**
     * Android only hands over the clipboard to the focused window, so the import waits for the focus.
     */
    private fun importClipboardRouteLink() {
        isClipboardImportPending = false
        AiRouteClipboard.markSeen(this)
        val clip = getSystemService(ClipboardManager::class.java)?.primaryClip
        val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        incomingLinkStore.push(IncomingLink.RoutePlannerImport.Clipboard(text))
    }

    private companion object {
        const val STATE_CLIPBOARD_IMPORT_PENDING = "clipboard_import_pending"
    }
}
