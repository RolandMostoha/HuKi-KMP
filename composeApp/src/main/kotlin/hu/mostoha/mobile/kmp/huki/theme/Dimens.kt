package hu.mostoha.mobile.kmp.huki.theme

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Dimens {
    val ExtraSmall = 3.dp
    val Small = 6.dp
    val SmallMedium = 8.dp
    val Medium = 10.dp
    val MediumLarge = 13.dp
    val Large = 16.dp
    val ExtraLarge = 24.dp
    val Huge = 30.dp

    val IconExtraSmall = 16.dp
    val IconSmall = 22.dp
    val IconMedium = 24.dp
    val IconLarge = 28.dp
    val IconContainer = 40.dp
    val HeaderActionSize = 48.dp
    val IconHero = 96.dp

    val InfoWindowTailWidth = 16.dp
    val InfoWindowTailHeight = 8.dp
    val InfoWindowMarkerPadding = 1.dp
    val InfoWindowNameMaxWidth = 160.dp
    val InfoWindowDescriptionMaxWidth = 220.dp
    val InfoWindowCommentButtonSize = 32.dp
    val FloatingActionElevation = 1.dp
    val FloatingActionSize = 56.dp
    val FloatingActionSpacing = 14.dp

    val ZoomControlWidth = 55.dp
    val ZoomControlIconSize = 54.dp

    val SectionSpacing = 18.dp
    val SectionHeaderSpacing = 8.dp

    val SheetButtonPeek = 16.dp
    val GpxDetailsJelSymbolSize = 20.dp
    val ButtonSmallMinHeight = 32.dp

    val RoutePlannerPeekHeight = 200.dp
    val RoutePlannerRowHeight = 48.dp

    /**
     * Map left visible below the status bar above a fully grown planner sheet.
     */
    val RoutePlannerMapPeekHeight = 100.dp
    val RoutePlannerWaypointIconColumnWidth = 20.dp
    val RoutePlannerConnectorWidth = 2.dp
    val RoutePlannerStopActionSize = 44.dp
    val RoutePlannerRemoveStopIconSize = 22.dp
    val RoutePlannerRemoveStopBackgroundSize = 36.dp

    /**
     * How far the stop card reaches past its row, so its stop icon stays in line with the plain rows.
     */
    val RoutePlannerStopCardInset = 8.dp

    val SheetCameraBottomOffset = 20.dp
    val ModalSheetBottomPadding = 30.dp
    val HikingLayerSettingsImageSize = 48.dp
    val OktSheetCameraBottomOffset = 44.dp

    val PlaceDetailsTitleMinFontSize = 13.sp

    val SearchBarLandscapeWidth = 350.dp

    val OktBadgeSize = 48.dp
    val OktStampCardWidth = 148.dp
    val OktStampCardHeight = 112.dp
    val OktStampIconSize = 30.dp
    val OktMarkerSize = 30.dp
    val OktSelectedMarkerSize = 40.dp
    val OktEdgeMarkerSize = 36.dp
    val OktTypeIconHeight = 44.dp
    val OktInfoWindowWidth = 290.dp
    val OktResumeFabSize = 56.dp

    val DestinationMarkerSize = 30.dp
    val DestinationSelectedMarkerSize = 40.dp
    val DestinationInfoWindowWidth = 290.dp
    val LandscapeIconSize = 48.dp
    val LandscapeDestinationCardWidth = 148.dp
    val LandscapeDestinationCardHeight = 112.dp
    val LandscapesDestinationSheetCameraBottomOffset = 44.dp

    val GpxContentPaddingPortrait = PaddingValues(
        top = 200.dp,
        start = 60.dp,
        bottom = 400.dp,
        end = 60.dp,
    )
    val GpxContentPaddingLandscape = PaddingValues(
        top = 70.dp,
        start = 60.dp,
        bottom = 60.dp,
        end = 60.dp,
    )
    val OfflineDownloadContentPaddingPortrait = PaddingValues(
        top = 104.dp,
        start = 48.dp,
        bottom = 500.dp,
        end = 48.dp,
    )
    val OfflineDownloadContentPaddingLandscape = PaddingValues(
        top = 72.dp,
        start = 48.dp,
        bottom = 48.dp,
        end = 48.dp,
    )

    /**
     * Room above the measured sheet for the area size pill and a gap below the area.
     */
    val OfflineDownloadSheetCameraBottomOffset = 72.dp

    val OfflineAreaDrawFramePaddingPortrait = PaddingValues(
        top = 96.dp,
        start = 24.dp,
        bottom = 0.dp,
        end = 24.dp,
    )
    val OfflineAreaDrawSizePillSpace = 56.dp
    val OfflineAreaDrawFramePaddingLandscape = PaddingValues(
        top = 72.dp,
        start = 424.dp,
        bottom = 56.dp,
        end = 72.dp,
    )

    /**
     * The region the offline area frame is centered in, also the camera padding while drawing: in portrait it ends
     * above the size pill, on top of the [panelHeight] tall download panel.
     */
    fun offlineAreaDrawFramePadding(isLandscape: Boolean, panelHeight: Dp?): PaddingValues =
        if (isLandscape) {
            OfflineAreaDrawFramePaddingLandscape
        } else {
            PaddingValues(
                top = OfflineAreaDrawFramePaddingPortrait.calculateTopPadding(),
                start = OfflineAreaDrawFramePaddingPortrait.calculateLeftPadding(LayoutDirection.Ltr),
                bottom = (panelHeight ?: 0.dp) + OfflineAreaDrawSizePillSpace,
                end = OfflineAreaDrawFramePaddingPortrait.calculateRightPadding(LayoutDirection.Ltr),
            )
        }

    val OfflineAreaDrawBarWidthLandscape = 376.dp
    val OfflineAreaDrawBarMaxWidth = 560.dp
    val OfflineAreaDrawFrameBorder = 2.5.dp
    val OfflineAreaDrawHandleRadius = 11.dp
    val OfflineAreaDrawHandleStroke = 3.dp
    val OfflineAreaDrawHandleTouchSize = 48.dp
    val OfflineAreaDrawEdgeHandleLength = 36.dp
    val OfflineAreaDrawEdgeHandleThickness = 14.dp
    val PlaceDetailsContentPaddingPortrait = PaddingValues(
        top = 150.dp,
        start = 60.dp,
        bottom = 280.dp,
        end = 60.dp,
    )
    val PlaceDetailsContentPaddingLandscape = PaddingValues(
        top = 70.dp,
        start = 60.dp,
        bottom = 60.dp,
        end = 60.dp,
    )
    val RoutePlannerContentPaddingPortrait = PaddingValues(
        top = 140.dp,
        start = 72.dp,
        bottom = 340.dp,
        end = 72.dp,
    )
    val RoutePlannerContentPaddingLandscape = PaddingValues(
        top = 80.dp,
        start = 80.dp,
        bottom = 80.dp,
        end = 80.dp,
    )
    val RoutePlannerSheetCameraBottomOffset = 56.dp

    /**
     * Fixed room for the hint card above the planner sheet while it shows, so it never covers the route's last stops.
     */
    val RoutePlannerHintCameraOffset = 112.dp

    /**
     * Share of the screen the planner sheet may at most take from the route's camera frame.
     */
    const val ROUTE_PLANNER_MAX_CAMERA_INSET_FRACTION = 0.55f

    val OktContentPaddingPortrait = PaddingValues(
        top = 120.dp,
        start = 40.dp,
        bottom = 0.dp,
        end = 40.dp,
    )
    val OktStartedContentPaddingPortrait = PaddingValues(
        top = 120.dp,
        start = 40.dp,
        bottom = 140.dp,
        end = 40.dp,
    )
    val LandscapesContentPaddingPortrait = PaddingValues(
        top = 120.dp,
        start = 42.dp,
        bottom = 156.dp,
        end = 42.dp,
    )

    val LandscapesDestinationContentPaddingPortrait = PaddingValues(
        top = 300.dp,
        start = 40.dp,
        bottom = 156.dp,
        end = 40.dp,
    )
    val LandscapesContentPaddingLandscape = PaddingValues(
        top = 40.dp,
        start = 40.dp,
        bottom = 40.dp,
        end = 40.dp,
    )
    val OktContentPaddingLandscape = PaddingValues(
        top = 40.dp,
        start = 40.dp,
        bottom = 40.dp,
        end = 40.dp,
    )

    val SidePanelWidth = 380.dp
    val SidePanelMargin = 16.dp
    val MenuSheetWidth = 640.dp
    val MenuSheetHeight = 760.dp

    /**
     * Camera padding that keeps the target in the map area next to the side panel.
     */
    fun sidePanelContentPadding(panelInset: Dp) =
        PaddingValues(
            top = 60.dp,
            start = panelInset + 60.dp,
            bottom = 60.dp,
            end = 60.dp,
        )
    val OfflineDownloadDoneIconSize = 56.dp
    val OfflineDownloadProgressLayerImageSize = 40.dp
    val OfflineDownloadLayerImageSize = 48.dp
    val OfflineDownloadTotalRowHeight = 32.dp
    val OfflineDownloadOpeningHeight = 280.dp
    val OfflineDownloadEstimateProgressSize = 16.dp
    val OfflineDownloadEstimateProgressStroke = 2.dp
    val OfflineAreaPillIconSize = 16.dp
}
