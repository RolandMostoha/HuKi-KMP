package hu.mostoha.mobile.kmp.huki.ui.features.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.window.core.layout.WindowSizeClass
import hu.mostoha.mobile.kmp.huki.model.domain.Sheet
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.ui.components.MapSidePanel

@Composable
internal fun SidePanelArea(content: @Composable BoxWithConstraintsScope.() -> Unit) {
    // A phone in landscape has little height to spare for the margin
    val isShort = isShortWindow()
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            // Not the keyboard's inset: a short window would leave Search only its header above it
            .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
            .padding(
                horizontal = Dimens.SidePanelMargin,
                vertical = if (isShort) Dimens.Small else Dimens.SidePanelMargin,
            ),
        contentAlignment = Alignment.BottomStart,
        content = content,
    )
}

@Composable
internal fun MapSidePanelHost(
    sheet: Sheet?,
    list: SidePanelList?,
    listContent: @Composable (list: SidePanelList, isPushed: Boolean) -> Unit,
    content: @Composable (sheet: Sheet, maxHeight: Dp) -> Unit,
) {
    SidePanelArea {
        val panelMaxHeight = maxHeight
        // An open sheet takes the place of a list opened as the panel's first page
        val root = sheet?.let { SidePanelRoot.SheetRoot(it) } ?: list?.let { SidePanelRoot.ListRoot(it) }
        AnimatedContent(
            targetState = root,
            transitionSpec = {
                (sidePanelEnterTransition() togetherWith sidePanelExitTransition()).using(SizeTransform(clip = false))
            },
            contentAlignment = Alignment.BottomStart,
            // Updates of the same sheet, like a GPX loading its details, stay in the shown panel
            contentKey = { target ->
                when (target) {
                    is SidePanelRoot.SheetRoot -> target.sheet::class
                    is SidePanelRoot.ListRoot -> target.list
                    null -> null
                }
            },
            label = "sidePanel",
        ) { target ->
            when (target) {
                is SidePanelRoot.SheetRoot -> SheetPanel(
                    sheet = target.sheet,
                    pushedList = list.takeIf { target.sheet is Sheet.Search },
                    maxHeight = panelMaxHeight,
                    content = content,
                    listContent = listContent,
                )
                is SidePanelRoot.ListRoot -> MapSidePanel(isFullHeight = true) {
                    listContent(target.list, false)
                }
                null -> Unit
            }
        }
    }
}

@Composable
private fun SheetPanel(
    sheet: Sheet,
    pushedList: SidePanelList?,
    maxHeight: Dp,
    content: @Composable (sheet: Sheet, maxHeight: Dp) -> Unit,
    listContent: @Composable (list: SidePanelList, isPushed: Boolean) -> Unit,
) {
    val isFullHeight = sheet.isFullHeightPanel()
    MapSidePanel(isFullHeight = isFullHeight) {
        if (isFullHeight) {
            content(sheet, maxHeight)
        } else {
            // A measured card scrolls when the window is shorter than it, e.g. a phone in landscape
            Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                content(sheet, maxHeight)
            }
        }
        // Search stays composed under a list pushed over it, so going back keeps its query
        AnimatedContent(
            targetState = pushedList,
            transitionSpec = {
                if (targetState != null) {
                    slideInHorizontally { it } togetherWith ExitTransition.KeepUntilTransitionsFinished
                } else {
                    EnterTransition.None togetherWith slideOutHorizontally { it }
                }
            },
            label = "sidePanelPushedList",
        ) { shown ->
            shown?.let { listContent(it, true) }
        }
    }
}

private sealed interface SidePanelRoot {
    data class SheetRoot(val sheet: Sheet) : SidePanelRoot

    data class ListRoot(val list: SidePanelList) : SidePanelRoot
}

/**
 * Leading map width the side panel covers, measured from the screen edge like the map's camera padding.
 */
@Composable
internal fun sidePanelMapInset(): Dp =
    WindowInsets.safeDrawing.asPaddingValues().calculateStartPadding(LocalLayoutDirection.current) +
        Dimens.SidePanelMargin + Dimens.SidePanelWidth

/**
 * True for a window under the medium height, like a phone in landscape.
 */
@Composable
internal fun isShortWindow(): Boolean =
    !currentWindowAdaptiveInfo().windowSizeClass.isHeightAtLeastBreakpoint(WindowSizeClass.HEIGHT_DP_MEDIUM_LOWER_BOUND)

internal fun sidePanelEnterTransition(): EnterTransition = slideInHorizontally { -it } + fadeIn()

internal fun sidePanelExitTransition(): ExitTransition = slideOutHorizontally { -it } + fadeOut()

// Lists take the panel's full height, cards keep their measured one
private fun Sheet.isFullHeightPanel(): Boolean = this is Sheet.Search || this is Sheet.Okt || this is Sheet.Landscapes
