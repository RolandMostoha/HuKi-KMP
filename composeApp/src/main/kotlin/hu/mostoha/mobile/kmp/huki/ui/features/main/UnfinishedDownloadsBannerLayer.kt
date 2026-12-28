package hu.mostoha.mobile.kmp.huki.ui.features.main

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.main.MainUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.OfflineAreaUiEvents
import hu.mostoha.mobile.kmp.huki.features.main.UnfinishedDownloadsBanner
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.components.StatusBanner
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString

private val BannerMaxWidth = 480.dp

@Composable
internal fun BoxScope.UnfinishedDownloadsBannerLayer(
    banner: UnfinishedDownloadsBanner?,
    usesSidePanel: Boolean,
    onEvent: (MainUiEvents) -> Unit,
) {
    var lastBanner by remember { mutableStateOf(banner) }
    LaunchedEffect(banner) {
        if (banner != null) lastBanner = banner
    }
    AnimatedVisibility(
        visible = banner != null,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = Modifier
            .align(Alignment.TopCenter)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .padding(start = if (usesSidePanel) sidePanelMapInset() else 0.dp)
            .padding(horizontal = Dimens.Large, vertical = Dimens.SmallMedium),
    ) {
        (banner ?: lastBanner)?.let { UnfinishedDownloadsBannerContent(banner = it, onEvent = onEvent) }
    }
}

@Composable
private fun UnfinishedDownloadsBannerContent(
    banner: UnfinishedDownloadsBanner,
    onEvent: (MainUiEvents) -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusBanner(
        iconResId = R.drawable.ic_download,
        title = mokoString(banner.title),
        subtitle = mokoString(banner.subtitle),
        closeContentDescription = mokoString(SharedRes.strings.a11y_close),
        closeTestTag = TestTags.OFFLINE_UNFINISHED_BANNER_CLOSE,
        onClose = { onEvent(OfflineAreaUiEvents.UnfinishedDownloadsDismissed) },
        onClick = { onEvent(OfflineAreaUiEvents.UnfinishedDownloadsContinueClicked) },
        onClickLabel = mokoString(SharedRes.strings.offline_unfinished_a11y_continue),
        type = banner.type,
        modifier = modifier
            .widthIn(max = BannerMaxWidth)
            .testTag(TestTags.OFFLINE_UNFINISHED_BANNER),
    )
}

@Preview(locale = "hu")
@Composable
private fun UnfinishedDownloadsBannerPreview() {
    HuKiTheme {
        UnfinishedDownloadsBannerContent(
            banner = UnfinishedDownloadsBanner(areaIds = listOf("1")),
            onEvent = {},
            modifier = Modifier.padding(Dimens.Large),
        )
    }
}

@Preview(locale = "en", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun UnfinishedDownloadsBannerManyDarkPreview() {
    HuKiTheme {
        UnfinishedDownloadsBannerContent(
            banner = UnfinishedDownloadsBanner(
                areaIds = listOf("1", "2"),
            ),
            onEvent = {},
            modifier = Modifier.padding(Dimens.Large),
        )
    }
}
