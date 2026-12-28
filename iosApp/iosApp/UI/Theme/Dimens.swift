import CoreGraphics
import Shared
import SwiftUI

enum Dimens {
    static let sectionSpacing: CGFloat = 18

    static let discoverFabSize: CGFloat = 52

    static let infoWindowCornerRadius: CGFloat = 16
    static let infoWindowTailWidth: CGFloat = 16
    static let infoWindowTailHeight: CGFloat = 8
    static let infoWindowMarkerPadding: CGFloat = 1
    static let infoWindowHorizontalPadding: CGFloat = 10
    static let infoWindowVerticalPadding: CGFloat = 6
    static let infoWindowLineSpacing: CGFloat = 2
    static let infoWindowNameFontSize: CGFloat = 13
    static let infoWindowNameMaxWidth: CGFloat = 160
    static let infoWindowDescriptionMaxWidth: CGFloat = 220
    static let infoWindowDetailsFontSize: CGFloat = 13
    static let infoWindowCommentButtonSize: CGFloat = 32
    static let infoWindowCommentIconSize: CGFloat = 15
    static let infoWindowCommentButtonSpacing: CGFloat = 12

    static let zoomControlIconSize: CGFloat = 20

    static let gpxContentPaddingPortrait = EdgeInsets(
        top: 120,
        leading: 60,
        bottom: 362,
        trailing: 60
    )
    static let gpxContentPaddingLandscape = EdgeInsets(
        top: 60,
        leading: 60,
        bottom: 60,
        trailing: 60
    )
    static let offlineDownloadSheetHeight: CGFloat = 380
    static let offlineDownloadSheetMaxHeight: CGFloat = 560
    /// Leaves room under the area for its size pill, above the sheet.
    static let offlineDownloadContentPaddingPortrait = EdgeInsets(
        top: 96,
        leading: 48,
        bottom: offlineDownloadSheetHeight + 64,
        trailing: 48
    )
    /// The region the offline area frame is centered in and the camera padding while drawing, inside the safe area:
    /// right of the side panel on wide windows, otherwise above the size pill on top of the `panelHeight` tall panel.
    static func offlineAreaDrawFramePadding(sidePanelInset: CGFloat, panelHeight: CGFloat) -> EdgeInsets {
        sidePanelInset > 0
            ? EdgeInsets(top: 48, leading: sidePanelInset + 40, bottom: 40, trailing: 64)
            : EdgeInsets(top: 48, leading: 24, bottom: panelHeight + offlineAreaDrawSizePillSpace, trailing: 24)
    }
    static let offlineAreaDrawSizePillSpace: CGFloat = 56
    static let offlineAreaDrawFrameBorder: CGFloat = 2.5
    static let offlineAreaDrawHandleSize: CGFloat = 22
    static let offlineAreaDrawPanelEdgeMargin: CGFloat = 8
    static let offlineAreaDrawHandleStroke: CGFloat = 3
    static let offlineAreaDrawHandleTouchSize: CGFloat = 48
    static let offlineAreaDrawEdgeHandleLength: CGFloat = 36
    static let offlineAreaDrawEdgeHandleThickness: CGFloat = 14
    static let offlineDownloadTotalRowHeight: CGFloat = 28
    static let offlineDownloadContentPaddingLandscape = EdgeInsets(
        top: 72,
        leading: 48,
        bottom: 48,
        trailing: 48
    )

    static let placeDetailsContentPaddingPortrait = EdgeInsets(
        top: 120,
        leading: 60,
        bottom: 260,
        trailing: 60
    )
    static let placeDetailsContentPaddingLandscape = EdgeInsets(
        top: 60,
        leading: 60,
        bottom: 60,
        trailing: 60
    )

    static func routePlannerContentPaddingPortrait(sheetHeight: CGFloat) -> EdgeInsets {
        EdgeInsets(
            top: 100,
            leading: 72,
            bottom: sheetHeight + 56,
            trailing: 72
        )
    }
    static let routePlannerContentPaddingLandscape = EdgeInsets(
        top: 80,
        leading: 80,
        bottom: 80,
        trailing: 80
    )

    static func oktContentPaddingPortrait(sheetHeight: CGFloat) -> EdgeInsets {
        EdgeInsets(
            top: 90,
            leading: 40,
            bottom: sheetHeight + 44,
            trailing: 40
        )
    }
    static let oktStartedContentPaddingPortrait = EdgeInsets(
        top: 120,
        leading: 40,
        bottom: 140,
        trailing: 40
    )
    static let oktContentPaddingLandscape = EdgeInsets(
        top: 40,
        leading: 40,
        bottom: 40,
        trailing: 40
    )

    static func landscapesContentPaddingPortrait(sheetHeight: CGFloat) -> EdgeInsets {
        EdgeInsets(
            top: 134,
            leading: 42,
            bottom: sheetHeight + 24,
            trailing: 42
        )
    }
    static func landscapesDestinationContentPaddingPortrait(sheetHeight: CGFloat) -> EdgeInsets {
        EdgeInsets(
            top: 300,
            leading: 40,
            bottom: sheetHeight + 44,
            trailing: 40
        )
    }
    static let landscapesContentPaddingLandscape = EdgeInsets(
        top: 40,
        leading: 40,
        bottom: 40,
        trailing: 40
    )

    static let oktDetentMinHeight = CGFloat(SharedDimens.shared.OKT_SHEET_MIN_HEIGHT)

    static func oktDetentHeight(screenHeight: CGFloat) -> CGFloat {
        max(screenHeight * SharedDimens.shared.OKT_SHEET_FRACTION, oktDetentMinHeight)
    }
    static func landscapesDetentHeight(screenHeight: CGFloat) -> CGFloat {
        max(
            screenHeight * SharedDimens.shared.LANDSCAPES_SHEET_FRACTION,
            SharedDimens.shared.LANDSCAPES_SHEET_MIN_HEIGHT
        )
    }
    static let oktBadgeSize: CGFloat = 48
    static let oktStampCardWidth: CGFloat = 148
    static let oktStampCardHeight: CGFloat = 112
    static let oktStampIconSize: CGFloat = 30
    static let oktMarkerSize: CGFloat = 30
    static let oktSelectedMarkerSize: CGFloat = 40
    static let oktEdgeMarkerSize: CGFloat = 36
    static let oktInfoWindowWidth: CGFloat = 290
    static let oktStopFabSize: CGFloat = 56
    static let destinationMarkerSize: CGFloat = 30
    static let destinationSelectedMarkerSize: CGFloat = 40
    static let destinationInfoWindowWidth: CGFloat = 290
    static let landscapeIconSize: CGFloat = 48
    static let landscapeDestinationCardWidth: CGFloat = 148
    static let landscapeDestinationCardHeight: CGFloat = 112

    static let gpxDetailsCollapsedDetentHeight: CGFloat = 302
    static let sheetCollapsedButtonPeek: CGFloat = 42
    static let gpxDetailsExpandedDetentHeight: CGFloat = 444
    static let gpxDetailsJelSymbolSize: CGFloat = 20

    static let placeDetailsDetentHeight: CGFloat = 215
    static let placeDetailsCollapsedDetentHeight: CGFloat = 200

    static let discoverDetentHeight: CGFloat = 400

    static let layersDetentHeight: CGFloat = 460
    static let layersPadDetentHeight: CGFloat = 500

    static let mapLabelScaleDetentHeight: CGFloat = 360
    static let hikingLayerSettingsImageSize: CGFloat = 48

    static let routePlannerDetentHeight: CGFloat = 520
    static let routePlannerMinimizedDetentHeight: CGFloat = 190
    /// Map left visible below the safe area above a fully grown planner sheet.
    static let routePlannerMapPeekHeight: CGFloat = 100
    /// Share of the screen the planner sheet may at most take from the route's camera frame.
    static let routePlannerMaxCameraInsetFraction: CGFloat = 0.55
    /// Fixed room for the long-press hint above the planner sheet, so it never covers the route's stops.
    static let routePlannerHintCameraOffset: CGFloat = 112

    static let whatsNewDetentHeight: CGFloat = 350

    static let sidePanelWidth: CGFloat = 380
    static let sidePanelCornerRadius: CGFloat = 32
    static let sidePanelMargin: CGFloat = 20
    /// Room below content that ends in a button, which a sheet gets from the home indicator area.
    static let sidePanelBottomPadding: CGFloat = 16
    /// The Menu's sheet on wide windows, a little larger than the default form sheet.
    static let menuSheetSize = CGSize(width: 640, height: 760)

    /// Camera padding that keeps the target in the map area right of the side panel.
    static func sidePanelContentPadding(panelInset: CGFloat) -> EdgeInsets {
        EdgeInsets(
            top: 60,
            leading: panelInset + 60,
            bottom: 60,
            trailing: 60
        )
    }
}
