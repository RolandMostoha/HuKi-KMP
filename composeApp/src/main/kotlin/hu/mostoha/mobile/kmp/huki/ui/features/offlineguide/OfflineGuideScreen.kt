package hu.mostoha.mobile.kmp.huki.ui.features.offlineguide

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.offlineguide.OfflineGuideUiEvents
import hu.mostoha.mobile.kmp.huki.features.offlineguide.OfflineGuideViewModel
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.components.GuideIntroCard
import hu.mostoha.mobile.kmp.huki.ui.components.ScreenViewEffect
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun OfflineGuideScreen(
    onBack: () -> Unit,
    onGpxCollectionClicked: () -> Unit,
    onOfflineAreasClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel = koinViewModel<OfflineGuideViewModel>()
    ScreenViewEffect { viewModel.onEvent(OfflineGuideUiEvents.ScreenViewed) }
    OfflineGuideContent(
        onBack = onBack,
        onGpxCollectionClicked = onGpxCollectionClicked,
        onOfflineAreasClicked = onOfflineAreasClicked,
        modifier = modifier,
    )
}

@Composable
private fun OfflineGuideContent(
    onBack: () -> Unit,
    onGpxCollectionClicked: () -> Unit,
    onOfflineAreasClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val screenColor = MaterialTheme.colorScheme.surfaceVariant
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .testTag(TestTags.OFFLINE_GUIDE_SCREEN_ROOT),
        containerColor = screenColor,
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text(text = mokoString(SharedRes.strings.offline_guide_title)) },
                navigationIcon = {
                    IconButton(
                        modifier = Modifier.testTag(TestTags.OFFLINE_GUIDE_BACK_BUTTON),
                        onClick = onBack,
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_back),
                            contentDescription = mokoString(SharedRes.strings.offline_guide_a11y_back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = screenColor,
                    scrolledContainerColor = screenColor,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(top = Dimens.Small, bottom = Dimens.ExtraLarge),
        ) {
            GuideIntroCard(
                iconResId = SharedRes.images.ic_no_internet.drawableResId,
                title = mokoString(SharedRes.strings.offline_guide_what_title),
                message = mokoString(SharedRes.strings.offline_guide_what_message),
            )
            OfflineGuideHowSection()
            OfflineGuideWhichSection()
            OfflineGuideCheckSection()
            OfflineGuideWithoutInternetSection()
            OfflineGuideLimitsSection()
            OfflineGuideDownloadSection(
                onGpxCollectionClicked = onGpxCollectionClicked,
                onOfflineAreasClicked = onOfflineAreasClicked,
            )
        }
    }
}

@Preview
@Composable
private fun OfflineGuideScreenPreview() {
    HuKiTheme {
        OfflineGuideContent(onBack = {}, onGpxCollectionClicked = {}, onOfflineAreasClicked = {})
    }
}

@Preview(uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun OfflineGuideScreenDarkPreview() {
    HuKiTheme {
        OfflineGuideContent(onBack = {}, onGpxCollectionClicked = {}, onOfflineAreasClicked = {})
    }
}

@Preview(widthDp = 800, heightDp = 400)
@Composable
private fun OfflineGuideScreenLandscapePreview() {
    HuKiTheme {
        OfflineGuideContent(onBack = {}, onGpxCollectionClicked = {}, onOfflineAreasClicked = {})
    }
}
