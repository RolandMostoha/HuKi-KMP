package hu.mostoha.mobile.kmp.huki.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme

/**
 * True for content hosted in the map's side panel rather than a bottom sheet.
 */
val LocalIsInSidePanel = staticCompositionLocalOf { false }

/**
 * Map-bound sheets open in a side panel next to the map on wide windows: tablets, unfolded foldables and phone
 * landscape. The window decides, never the device, so a narrow split screen keeps the bottom sheets.
 */
@Composable
fun usesSidePanel(): Boolean =
    currentWindowAdaptiveInfo().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)

/**
 * The navigation bar room below a sheet's content; the side panel already ends above it.
 */
@Composable
fun sheetBottomInset(): Dp =
    if (LocalIsInSidePanel.current) 0.dp else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

@Composable
fun MapSidePanel(isFullHeight: Boolean, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Surface(
        modifier = modifier
            .width(Dimens.SidePanelWidth)
            .then(if (isFullHeight) Modifier.fillMaxHeight() else Modifier.wrapContentHeight()),
        shape = RoundedCornerShape(Dimens.ExtraLarge),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = Dimens.Small,
    ) {
        CompositionLocalProvider(LocalIsInSidePanel provides true) {
            Box(content = content)
        }
    }
}

@Preview(widthDp = 600, heightDp = 400)
@Composable
private fun MapSidePanelPreview() {
    HuKiTheme {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomStart,
        ) {
            Surface(color = Color(0xFFB7D7A8), modifier = Modifier.fillMaxSize()) {}
            MapSidePanel(isFullHeight = false, modifier = Modifier.padding(Dimens.SidePanelMargin)) {
                Text(
                    text = "Place details",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(Dimens.ExtraLarge),
                )
            }
        }
    }
}
