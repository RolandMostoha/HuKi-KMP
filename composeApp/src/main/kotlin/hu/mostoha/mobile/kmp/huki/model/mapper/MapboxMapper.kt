package hu.mostoha.mobile.kmp.huki.model.mapper

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mapbox.geojson.Feature
import com.mapbox.geojson.LineString
import com.mapbox.geojson.Point
import com.mapbox.maps.CameraOptions
import com.mapbox.maps.CameraState
import com.mapbox.maps.EdgeInsets
import com.mapbox.maps.SymbolScaleBehavior
import com.mapbox.maps.interactions.FeaturesetFeature
import hu.mostoha.mobile.kmp.huki.model.domain.CameraPosition
import hu.mostoha.mobile.kmp.huki.model.domain.ContentPadding
import hu.mostoha.mobile.kmp.huki.model.domain.Location
import hu.mostoha.mobile.kmp.huki.model.domain.MapLabelScale
import hu.mostoha.mobile.kmp.huki.model.domain.MapPoi
import hu.mostoha.mobile.kmp.huki.model.domain.SlopeSegment
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.SlopeColorScale
import hu.mostoha.mobile.kmp.huki.util.MapConstants
import hu.mostoha.mobile.kmp.huki.util.dpToPx

fun CameraPosition.toCameraOptions(): CameraOptions =
    CameraOptions.Builder()
        .center(location.toPoint())
        .zoom(zoom)
        .bearing(bearing)
        .pitch(pitch)
        .build()

fun Location.toPoint(): Point = Point.fromLngLat(longitude, latitude)

fun Point.toLocation(): Location = Location(latitude = latitude(), longitude = longitude())

fun FeaturesetFeature<*>.toMapPoi(): MapPoi? {
    val name = properties.optString(MapConstants.POI_NAME_PROPERTY).takeIf { it.isNotBlank() } ?: return null
    val point = geometry as? Point ?: return null
    return MapPoi(
        name = name,
        location = point.toLocation(),
        maki = properties.optString(MapConstants.POI_MAKI_PROPERTY).takeIf { it.isNotBlank() },
        poiClass = properties.optString(MapConstants.POI_CLASS_PROPERTY).takeIf { it.isNotBlank() },
        elevation = (properties.opt(MapConstants.POI_ELEVATION_PROPERTY) as? Number)?.toInt(),
    )
}

fun List<Location>.toPoints(): List<Point> = map { it.toPoint() }

fun List<Location>.toLineString(): LineString = LineString.fromLngLats(this.toPoints())

const val SLOPE_COLOR_PROPERTY = "color"

fun List<SlopeSegment>.toSlopeFeatures(colorScale: SlopeColorScale): List<Feature> =
    map { segment ->
        Feature.fromGeometry(segment.locations.toLineString()).apply {
            addStringProperty(SLOPE_COLOR_PROPERTY, colorScale.colorHex(segment.slopePercent))
        }
    }

fun CameraState.toCameraPosition() =
    CameraPosition(
        location = center.toLocation(),
        zoom = zoom,
        bearing = bearing,
        pitch = pitch,
    )

fun ContentPadding.toEdgeInset(
    density: Density,
    isLandscape: Boolean,
    routePlannerBottomInset: Dp? = null,
    listSheetHeight: Dp? = null,
    sidePanelInset: Dp = 0.dp,
): EdgeInsets =
    // A started OKT section closes its sheet, so the map has no panel to leave room for
    if (sidePanelInset > 0.dp &&
        this != ContentPadding.MAP_OKT_STARTED &&
        this != ContentPadding.MAP_OFFLINE_AREA_DRAW
    ) {
        Dimens.sidePanelContentPadding(sidePanelInset).toEdgeInset(density)
    } else {
        toSheetEdgeInset(density, isLandscape, routePlannerBottomInset, listSheetHeight)
    }

private fun ContentPadding.toSheetEdgeInset(
    density: Density,
    isLandscape: Boolean,
    routePlannerBottomInset: Dp?,
    listSheetHeight: Dp?,
): EdgeInsets =
    when (this) {
        ContentPadding.MAP_GPX -> if (isLandscape) {
            Dimens.GpxContentPaddingLandscape
        } else {
            Dimens.GpxContentPaddingPortrait
        }.toEdgeInset(density)
        ContentPadding.MAP_OKT -> if (isLandscape) {
            Dimens.OktContentPaddingLandscape
        } else {
            Dimens.OktContentPaddingPortrait
        }.withBottom(listSheetHeight, Dimens.OktSheetCameraBottomOffset).toEdgeInset(density)
        ContentPadding.MAP_OKT_STARTED -> if (isLandscape) {
            Dimens.OktContentPaddingLandscape
        } else {
            Dimens.OktStartedContentPaddingPortrait
        }.toEdgeInset(density)
        ContentPadding.MAP_LANDSCAPES -> if (isLandscape) {
            Dimens.LandscapesContentPaddingLandscape
        } else {
            Dimens.LandscapesContentPaddingPortrait.withBottom(listSheetHeight)
        }.toEdgeInset(density)
        ContentPadding.MAP_LANDSCAPES_DESTINATION -> if (isLandscape) {
            Dimens.LandscapesContentPaddingLandscape
        } else {
            Dimens.LandscapesDestinationContentPaddingPortrait
                .withBottom(listSheetHeight, Dimens.LandscapesDestinationSheetCameraBottomOffset)
        }.toEdgeInset(density)
        ContentPadding.MAP_PLACE_DETAILS -> if (isLandscape) {
            Dimens.PlaceDetailsContentPaddingLandscape
        } else {
            Dimens.PlaceDetailsContentPaddingPortrait
        }.toEdgeInset(density)
        ContentPadding.MAP_OFFLINE_DOWNLOAD -> if (isLandscape) {
            Dimens.OfflineDownloadContentPaddingLandscape
        } else {
            Dimens.OfflineDownloadContentPaddingPortrait
                .withBottom(listSheetHeight, Dimens.OfflineDownloadSheetCameraBottomOffset)
        }.toEdgeInset(density)
        ContentPadding.MAP_OFFLINE_AREA_DRAW -> Dimens.offlineAreaDrawFramePadding(isLandscape, listSheetHeight)
            .toEdgeInset(density)
        ContentPadding.MAP_ROUTE_PLANNER -> if (isLandscape) {
            Dimens.RoutePlannerContentPaddingLandscape
        } else {
            Dimens.RoutePlannerContentPaddingPortrait
                .withBottom(routePlannerBottomInset, Dimens.RoutePlannerSheetCameraBottomOffset)
        }.toEdgeInset(density)
    }

private fun PaddingValues.withBottom(bottom: Dp?, offset: Dp = Dimens.SheetCameraBottomOffset): PaddingValues =
    if (bottom == null) {
        this
    } else {
        PaddingValues(
            top = calculateTopPadding(),
            start = calculateLeftPadding(LayoutDirection.Ltr),
            bottom = bottom + offset,
            end = calculateRightPadding(LayoutDirection.Ltr),
        )
    }

private fun PaddingValues.toEdgeInset(density: Density): EdgeInsets =
    EdgeInsets(
        calculateTopPadding().dpToPx(density).toDouble(),
        calculateLeftPadding(LayoutDirection.Ltr).dpToPx(density).toDouble(),
        calculateBottomPadding().dpToPx(density).toDouble(),
        calculateRightPadding(LayoutDirection.Ltr).dpToPx(density).toDouble(),
    )

fun MapLabelScale.toSymbolScaleBehavior(): SymbolScaleBehavior =
    if (followSystem) {
        SymbolScaleBehavior.system(MapLabelScale::coerceFactor)
    } else {
        SymbolScaleBehavior.fixed(factor)
    }
