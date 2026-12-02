package hu.mostoha.mobile.kmp.huki.ui.features.main

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import hu.mostoha.mobile.kmp.huki.features.main.GpxUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.MainUiEvents
import hu.mostoha.mobile.kmp.huki.model.domain.Sheet
import hu.mostoha.mobile.kmp.huki.model.domain.isStandard
import hu.mostoha.mobile.kmp.huki.ui.features.destinations.DestinationsScreen
import hu.mostoha.mobile.kmp.huki.ui.features.gpxcollection.GpxCollectionScreen
import hu.mostoha.mobile.kmp.huki.ui.features.placehistory.PlaceHistoryScreen

/**
 * A list of places on the map, shown in the side panel on wide windows so the map stays visible next to it.
 */
enum class SidePanelList { DESTINATIONS, PLACE_HISTORY, GPX_COLLECTION }

/**
 * The list shown in the side panel, opened as its first page or pushed over Search.
 */
@Stable
internal class SidePanelListController(
    private val state: MutableState<SidePanelList?>,
    private val usesSidePanel: State<Boolean>,
    private val navigate: State<(SidePanelList) -> Unit>,
) {
    val list: SidePanelList?
        get() = state.value.takeIf { usesSidePanel.value }

    /**
     * Opens the list in the side panel on wide windows and as its full-screen page on narrow ones.
     */
    fun open(list: SidePanelList) {
        if (usesSidePanel.value) state.value = list else navigate.value(list)
    }

    fun close() {
        state.value = null
    }
}

@Composable
internal fun rememberSidePanelListController(
    usesSidePanel: Boolean,
    sheet: Sheet?,
    navigate: (SidePanelList) -> Unit,
): SidePanelListController {
    val state = rememberSaveable { mutableStateOf<SidePanelList?>(null) }
    val currentUsesSidePanel = rememberUpdatedState(usesSidePanel)
    val currentNavigate = rememberUpdatedState(navigate)
    val controller = remember { SidePanelListController(state, currentUsesSidePanel, currentNavigate) }
    // A picked item opens its sheet, which takes the list's place
    val panelSheetKey = sheet?.takeIf { it.isStandard() }?.let { it::class }
    var lastPanelSheetKey by remember { mutableStateOf(panelSheetKey) }
    LaunchedEffect(panelSheetKey) {
        if (panelSheetKey != lastPanelSheetKey) {
            lastPanelSheetKey = panelSheetKey
            if (panelSheetKey != null) state.value = null
        }
    }
    // A narrowed window continues the list as its full-screen page
    LaunchedEffect(usesSidePanel) {
        if (!usesSidePanel) {
            state.value?.let { list ->
                state.value = null
                navigate(list)
            }
        }
    }
    return controller
}

@Composable
internal fun SidePanelListPage(
    list: SidePanelList,
    isPushed: Boolean,
    onClose: () -> Unit,
    onEvent: (MainUiEvents) -> Unit,
    onGpxGuideClicked: () -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        keyboardController?.hide()
    }
    BackHandler(onBack = onClose)
    // A new owner per opening, like a navigation entry, so a list starts fresh
    CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner()) {
        when (list) {
            SidePanelList.DESTINATIONS -> DestinationsScreen(
                onBack = onClose,
                onShowOnMap = { onEvent(MainUiEvents.DestinationSelected(it.id)) },
                onOpenRoute = { onEvent(MainUiEvents.DestinationRouteSelected(it.id)) },
                isClosable = !isPushed,
            )
            SidePanelList.PLACE_HISTORY -> PlaceHistoryScreen(
                onBack = onClose,
                onOpenPlace = { osmType, osmId -> onEvent(MainUiEvents.HistoryPlaceSelected(osmType, osmId)) },
                isClosable = !isPushed,
            )
            SidePanelList.GPX_COLLECTION -> GpxCollectionScreen(
                onBack = onClose,
                onOpenTutorial = onGpxGuideClicked,
                onOpenGpx = { onEvent(GpxUiEvents.GpxFileReopened(it)) },
                onOpenRoutePlanner = { onEvent(GpxUiEvents.GpxReplanRequested(it)) },
                isClosable = !isPushed,
            )
        }
    }
}
