package hu.mostoha.mobile.kmp.huki.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.RouteStats
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.util.formatter.DistanceFormatter
import hu.mostoha.mobile.kmp.huki.util.formatter.TravelTimeFormatter
import hu.mostoha.mobile.kmp.huki.util.mokoString

private const val EMPTY_VALUE = "-"

@Composable
fun RouteStatsRow(routeStats: RouteStats?, modifier: Modifier = Modifier, style: StatChipStyle = StatChipStyle.Large) {
    RouteStatsRow(
        travelTime = routeStats?.let { mokoString(TravelTimeFormatter.formatTravelTime(it.travelTime)) } ?: EMPTY_VALUE,
        distance = routeStats?.let { DistanceFormatter.formatDistance(it.distance) } ?: EMPTY_VALUE,
        incline = routeStats?.let { DistanceFormatter.formatMeters(it.incline) } ?: EMPTY_VALUE,
        decline = routeStats?.let { DistanceFormatter.formatMeters(it.decline) } ?: EMPTY_VALUE,
        modifier = modifier,
        style = style,
    )
}

@Composable
fun RouteStatsRow(
    travelTime: String,
    distance: String,
    incline: String,
    decline: String,
    modifier: Modifier = Modifier,
    style: StatChipStyle = StatChipStyle.Large,
) {
    val stats = listOf(
        RouteStat(R.drawable.ic_clock_filled, travelTime, mokoString(SharedRes.strings.gpx_details_travel_time)),
        RouteStat(R.drawable.ic_place_circle_filled, distance, mokoString(SharedRes.strings.gpx_details_distance)),
        RouteStat(R.drawable.ic_trending_up, incline, mokoString(SharedRes.strings.gpx_details_incline)),
        RouteStat(R.drawable.ic_trending_down, decline, mokoString(SharedRes.strings.gpx_details_decline)),
    )
    val rowSpacing = if (style == StatChipStyle.Large) Dimens.Medium else Dimens.SmallMedium
    SubcomposeLayout(modifier) { constraints ->
        val slotWidth = (constraints.maxWidth - rowSpacing.roundToPx() * (stats.size - 1)) / stats.size
        val fitsInOneRow = !constraints.hasBoundedWidth ||
            subcompose(RouteStatsSlot.Measure) { stats.forEach { RouteStatChip(it, style) } }
                .all { it.maxIntrinsicWidth(Constraints.Infinity) <= slotWidth }
        val placeable = if (fitsInOneRow) {
            subcompose(RouteStatsSlot.Row) {
                Row(horizontalArrangement = Arrangement.spacedBy(rowSpacing)) {
                    stats.forEach { RouteStatChip(it, style, Modifier.weight(1f)) }
                }
            }
        } else {
            subcompose(RouteStatsSlot.Grid) {
                FlowRow(
                    maxItemsInEachRow = 2,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.SmallMedium),
                    verticalArrangement = Arrangement.spacedBy(Dimens.SmallMedium),
                ) {
                    stats.forEach { RouteStatChip(it, StatChipStyle.Compact, Modifier.weight(1f)) }
                }
            }
        }.first().measure(constraints)
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
}

@Composable
private fun RouteStatChip(stat: RouteStat, style: StatChipStyle, modifier: Modifier = Modifier) {
    StatChip(
        iconResId = stat.iconResId,
        value = stat.value,
        label = stat.label,
        style = style,
        modifier = modifier,
    )
}

private data class RouteStat(
    @DrawableRes val iconResId: Int,
    val value: String,
    val label: String,
)

private enum class RouteStatsSlot { Measure, Row, Grid }

@Preview
@Composable
private fun RouteStatsRowPreview() {
    HuKiTheme {
        RouteStatsRow(
            travelTime = "7h 28m",
            distance = "24.6 km",
            incline = "820 m",
            decline = "760 m",
        )
    }
}

@Preview
@Composable
private fun RouteStatsRowCompactPreview() {
    HuKiTheme {
        RouteStatsRow(
            travelTime = "7h 28m",
            distance = "24.6 km",
            incline = "820 m",
            decline = "760 m",
            style = StatChipStyle.Compact,
        )
    }
}

@Preview
@Composable
private fun RouteStatsRowEmptyPreview() {
    HuKiTheme {
        RouteStatsRow(routeStats = null, style = StatChipStyle.Compact)
    }
}

@Preview(fontScale = 2f)
@Composable
private fun RouteStatsRowLargeFontPreview() {
    HuKiTheme {
        RouteStatsRow(
            travelTime = "7h 28m",
            distance = "24.6 km",
            incline = "820 m",
            decline = "760 m",
            style = StatChipStyle.Compact,
        )
    }
}
