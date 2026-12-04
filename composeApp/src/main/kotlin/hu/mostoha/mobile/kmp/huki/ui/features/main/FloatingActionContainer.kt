package hu.mostoha.mobile.kmp.huki.ui.features.main

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.main.MainUiState
import hu.mostoha.mobile.kmp.huki.model.domain.MyLocationStatus
import hu.mostoha.mobile.kmp.huki.model.domain.SupportAnimal
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.components.usesSidePanel
import hu.mostoha.mobile.kmp.huki.ui.features.landscapes.LandscapesResumeFab
import hu.mostoha.mobile.kmp.huki.ui.features.okt.OktResumeFab
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.rememberLastNonNull

@Composable
fun FloatingActionContainer(
    mainUiState: MainUiState,
    onSearchClicked: () -> Unit,
    onLayersClicked: () -> Unit,
    onDiscoverClicked: () -> Unit,
    onMyLocationClicked: () -> Unit,
    onMyLocationLongClicked: () -> Unit,
    onZoomInClicked: () -> Unit,
    onZoomOutClicked: () -> Unit,
    onGpxToggleLineClicked: () -> Unit,
    onGpxToggleDistancesClicked: () -> Unit,
    onGpxToggleSlopeColorsClicked: () -> Unit,
    onGpxReverseDirectionClicked: () -> Unit,
    onGpxOverviewClicked: () -> Unit,
    onGpxClearClicked: () -> Unit,
    onOktResumeClicked: () -> Unit,
    onLandscapesResumeClicked: () -> Unit,
    onMenuClicked: () -> Unit,
    onSupportClicked: () -> Unit,
    modifier: Modifier = Modifier,
    isPanelOpen: Boolean = false,
) {
    // A list in the side panel covers the controls like a sheet does
    val isMapClear = mainUiState.sheet == null && !isPanelOpen
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isWide = usesSidePanel()
    val isSearchBarVisible = mainUiState.isSearchBarVisible && isMapClear
    val fabStartPadding = Dimens.Medium + Dimens.Medium
    val fabBottomPadding = if (isLandscape) Dimens.Small else Dimens.Small + Dimens.Large
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(bottom = Dimens.Small),
    ) {
        val okt = mainUiState.mapUiState.okt
        // Keeps the last section so the FAB can still slide out after OKT is cleared
        val resumeSection = rememberLastNonNull(okt?.selectedSection)
        AnimatedVisibility(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = fabStartPadding, bottom = fabBottomPadding),
            visible = isMapClear && okt != null,
            enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
        ) {
            resumeSection?.let { OktResumeFab(section = it, onClick = onOktResumeClicked) }
        }
        val landscapes = mainUiState.mapUiState.landscapes
        // Keeps the last grouping so the FAB can still slide out after Landscapes are closed
        val resumeGrouping = rememberLastNonNull(landscapes?.grouping)
        AnimatedVisibility(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = fabStartPadding, bottom = fabBottomPadding),
            visible = isMapClear && landscapes != null,
            enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
        ) {
            resumeGrouping?.let { LandscapesResumeFab(grouping = it, onClick = onLandscapesResumeClicked) }
        }
        if (isWide) {
            // Wide: search bar bottom-start with a fixed width, FABs dropped to bottom-end.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        horizontal = Dimens.Medium,
                        vertical = Dimens.Small,
                    ),
            ) {
                DiscoverFabAction(
                    modifier = Modifier.padding(bottom = Dimens.Large),
                    visible = isSearchBarVisible,
                    onDiscoverClicked = onDiscoverClicked,
                )
                SearchBarAction(
                    visible = isSearchBarVisible,
                    searchBarModifier = Modifier.width(Dimens.SearchBarLandscapeWidth),
                    supporterAnimal = mainUiState.supporterAnimal,
                    onSearchClicked = onSearchClicked,
                    onMenuClicked = onMenuClicked,
                    onSupportClicked = onSupportClicked,
                )
            }
            FabColumnAction(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        horizontal = Dimens.Medium,
                        vertical = Dimens.Small,
                    ),
                mainUiState = mainUiState,
                isVisible = isMapClear,
                onLayersClicked = onLayersClicked,
                onMyLocationClicked = onMyLocationClicked,
                onMyLocationLongClicked = onMyLocationLongClicked,
                onZoomInClicked = onZoomInClicked,
                onZoomOutClicked = onZoomOutClicked,
            )
        } else {
            // Portrait: FABs stacked above a full-width search bar.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        horizontal = Dimens.Medium,
                        vertical = Dimens.Small,
                    ),
                horizontalAlignment = Alignment.End,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = Dimens.Large),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    DiscoverFabAction(
                        modifier = Modifier.padding(start = Dimens.Medium),
                        visible = isSearchBarVisible,
                        onDiscoverClicked = onDiscoverClicked,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    FabColumnAction(
                        mainUiState = mainUiState,
                        isVisible = isMapClear,
                        onLayersClicked = onLayersClicked,
                        onMyLocationClicked = onMyLocationClicked,
                        onMyLocationLongClicked = onMyLocationLongClicked,
                        onZoomInClicked = onZoomInClicked,
                        onZoomOutClicked = onZoomOutClicked,
                    )
                }
                SearchBarAction(
                    visible = isSearchBarVisible,
                    searchBarModifier = Modifier.padding(horizontal = Dimens.Medium),
                    supporterAnimal = mainUiState.supporterAnimal,
                    onSearchClicked = onSearchClicked,
                    onMenuClicked = onMenuClicked,
                    onSupportClicked = onSupportClicked,
                )
            }
        }
        AnimatedVisibility(
            modifier = Modifier.align(Alignment.BottomStart),
            visible = isMapClear && mainUiState.mapUiState.isGpxShown,
            enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
        ) {
            GpxControlMenu(
                isRouteVisible = mainUiState.mapUiState.gpxRouteVisible,
                isAllDistancesVisible = mainUiState.mapUiState.allDistancesVisible,
                isSlopeColorsAvailable = mainUiState.mapUiState.gpxDetails?.hasSlopeSegments == true,
                isSlopeColorsVisible = mainUiState.mapUiState.gpxSlopeColorsVisible,
                isReversible = mainUiState.mapUiState.gpxDetails?.isReversible == true,
                onToggleLineClicked = onGpxToggleLineClicked,
                onToggleDistancesClicked = onGpxToggleDistancesClicked,
                onToggleSlopeColorsClicked = onGpxToggleSlopeColorsClicked,
                onReverseDirectionClicked = onGpxReverseDirectionClicked,
                onOverviewClicked = onGpxOverviewClicked,
                onClearClicked = onGpxClearClicked,
                buttonStartPadding = fabStartPadding,
                buttonBottomPadding = fabBottomPadding,
            )
        }
    }
}

@Composable
private fun FabColumnAction(
    mainUiState: MainUiState,
    isVisible: Boolean,
    onLayersClicked: () -> Unit,
    onMyLocationClicked: () -> Unit,
    onMyLocationLongClicked: () -> Unit,
    onZoomInClicked: () -> Unit,
    onZoomOutClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        modifier = modifier,
        visible = isVisible,
        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
    ) {
        Column(
            modifier = Modifier
                .padding(end = Dimens.Medium)
                .wrapContentWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.FloatingActionSpacing),
        ) {
            AnimatedVisibility(
                visible = mainUiState.isZoomControlsVisible,
                enter = fadeIn() + scaleIn(),
                exit = fadeOut() + scaleOut(),
            ) {
                MapZoomControls(
                    modifier = Modifier.padding(bottom = Dimens.ExtraSmall),
                    onZoomInClicked = onZoomInClicked,
                    onZoomOutClicked = onZoomOutClicked,
                )
            }
            FloatingActionButton(
                containerColor = MaterialTheme.colorScheme.surface,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = Dimens.FloatingActionElevation,
                ),
                shape = CircleShape,
                onClick = {
                    if (!mainUiState.isGpxLoading && !mainUiState.isOktLoading) {
                        onLayersClicked()
                    }
                },
            ) {
                if (mainUiState.isGpxLoading || mainUiState.isOktLoading) {
                    LoadingIndicator(
                        modifier = Modifier.size(24.dp),
                    )
                } else {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_fab_layers),
                        contentDescription = mokoString(SharedRes.strings.layers_a11y_fab),
                    )
                }
            }
            FloatingActionButton(
                modifier = Modifier.testTag(TestTags.MAIN_FAB_MY_LOCATION_BUTTON),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = Dimens.FloatingActionElevation,
                ),
                shape = CircleShape,
                onClick = {},
            ) {
                val myLocationStatus = mainUiState.myLocationState.myLocationStatus
                val myLocationIconRes = when (myLocationStatus) {
                    MyLocationStatus.Default -> R.drawable.ic_fab_my_location_default
                    MyLocationStatus.Following -> R.drawable.ic_fab_my_location_following
                    MyLocationStatus.FollowingLiveCompass -> R.drawable.ic_fab_my_location_live_compass
                    MyLocationStatus.NotAvailable -> R.drawable.ic_fab_my_location_default
                }
                Box(
                    modifier = Modifier
                        .size(Dimens.FloatingActionSize)
                        .combinedClickable(
                            enabled = !mainUiState.isMyLocationLoading,
                            onClick = onMyLocationClicked,
                            onLongClick = onMyLocationLongClicked,
                            onClickLabel = mokoString(myLocationStatus.a11yId),
                            onLongClickLabel = mokoString(SharedRes.strings.my_location_a11y_live_compass),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (mainUiState.isMyLocationLoading) {
                        LoadingIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Icon(
                            imageVector = ImageVector.vectorResource(myLocationIconRes),
                            contentDescription = mokoString(myLocationStatus.a11yId),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DiscoverFabAction(visible: Boolean, onDiscoverClicked: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        modifier = modifier,
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut(),
    ) {
        FloatingActionButton(
            modifier = Modifier.testTag(TestTags.MAIN_FAB_DISCOVER_BUTTON),
            containerColor = MaterialTheme.colorScheme.surface,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = Dimens.FloatingActionElevation,
            ),
            shape = CircleShape,
            onClick = onDiscoverClicked,
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_backpack),
                contentDescription = mokoString(SharedRes.strings.discover_a11y_fab),
                modifier = Modifier.size(Dimens.IconLarge),
            )
        }
    }
}

@Composable
private fun SearchBarAction(
    visible: Boolean,
    supporterAnimal: SupportAnimal?,
    onSearchClicked: () -> Unit,
    onMenuClicked: () -> Unit,
    onSupportClicked: () -> Unit,
    modifier: Modifier = Modifier,
    searchBarModifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    // Unclipped shrink moves the bar down by its own height, the slide adds the gap below it to exit under the nav bar
    val bottomGap = WindowInsets.safeDrawing.getBottom(density) +
        with(density) { (Dimens.Small + Dimens.Small).roundToPx() }
    AnimatedVisibility(
        modifier = modifier,
        visible = visible,
        enter = expandVertically(expandFrom = Alignment.Top, clip = false) +
            slideInVertically(initialOffsetY = { bottomGap }) +
            fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Top, clip = false) +
            slideOutVertically(targetOffsetY = { bottomGap }) +
            fadeOut(),
    ) {
        SearchBar(
            modifier = searchBarModifier,
            supporterAnimal = supporterAnimal,
            onSearchClick = onSearchClicked,
            onMenuClick = onMenuClicked,
            onSupportClick = onSupportClicked,
        )
    }
}

@Preview
@Composable
private fun MainContentPreview() {
    HuKiTheme {
        FloatingActionContainer(
            mainUiState = MainUiState(),
            onSearchClicked = {},
            onLayersClicked = {},
            onDiscoverClicked = {},
            onMyLocationClicked = {},
            onMyLocationLongClicked = {},
            onZoomInClicked = {},
            onZoomOutClicked = {},
            onGpxToggleLineClicked = {},
            onGpxToggleDistancesClicked = {},
            onGpxToggleSlopeColorsClicked = {},
            onGpxReverseDirectionClicked = {},
            onGpxOverviewClicked = {},
            onGpxClearClicked = {},
            onOktResumeClicked = {},
            onLandscapesResumeClicked = {},
            onMenuClicked = {},
            onSupportClicked = {},
        )
    }
}
