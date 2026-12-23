package hu.mostoha.mobile.kmp.huki.ui.features.hikingtrails

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.JelSymbol
import hu.mostoha.mobile.kmp.huki.model.domain.TrailRoute
import hu.mostoha.mobile.kmp.huki.model.domain.TrailSymbol
import hu.mostoha.mobile.kmp.huki.model.mapper.toLengthText
import hu.mostoha.mobile.kmp.huki.model.mapper.toTrailSymbol
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HikingVectorStyle
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.dividerColor
import hu.mostoha.mobile.kmp.huki.ui.components.DragHandle
import hu.mostoha.mobile.kmp.huki.ui.components.InfoTooltipBox
import hu.mostoha.mobile.kmp.huki.ui.components.sheetBottomInset
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId
import kotlinx.coroutines.launch
import org.maplibre.spatialk.units.extensions.kilometers

@Composable
fun HikingTrailsBottomSheet(
    routes: List<TrailRoute>,
    selectedRouteId: Long?,
    onRouteClick: (TrailRoute) -> Unit,
    onSymbolClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The map above stays tappable, so a long list scrolls instead of covering it
    val maxListHeight = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() } * 0.45f
    Card(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight()
            .testTagAsResourceId(TestTags.HIKING_TRAILS_SHEET),
        shape = RoundedCornerShape(topStart = Dimens.ExtraLarge, topEnd = Dimens.ExtraLarge),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = Dimens.Small),
    ) {
        Column(modifier = Modifier.padding(top = Dimens.Small, bottom = sheetBottomInset() + Dimens.Large)) {
            DragHandle(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                verticalPadding = Dimens.SmallMedium,
            )
            HikingTrailsHeader(routeCount = routes.size, onCloseClick = onCloseClick)
            Column(
                modifier = Modifier
                    .padding(top = Dimens.Small)
                    .heightIn(max = maxListHeight)
                    .verticalScroll(rememberScrollState()),
            ) {
                routes.forEachIndexed { index, route ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = SignDividerInset, end = Dimens.Large),
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.dividerColor,
                        )
                    }
                    TrailRouteRow(
                        route = route,
                        isSelected = route.id == selectedRouteId,
                        onClick = { onRouteClick(route) },
                        onSymbolClick = onSymbolClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun HikingTrailsHeader(routeCount: Int, onCloseClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = Dimens.Large, end = Dimens.Medium),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mokoString(SharedRes.strings.hiking_trails_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.semantics { heading() },
            )
            if (routeCount > 1) {
                Text(
                    text = mokoString(SharedRes.strings.hiking_trails_subtitle, routeCount),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(
            onClick = onCloseClick,
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            modifier = Modifier.testTagAsResourceId(TestTags.HIKING_TRAILS_CLOSE_BUTTON),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_close),
                contentDescription = mokoString(SharedRes.strings.a11y_close),
            )
        }
    }
}

@Composable
private fun TrailRouteRow(
    route: TrailRoute,
    isSelected: Boolean,
    onClick: () -> Unit,
    onSymbolClick: () -> Unit,
) {
    ListItem(
        headlineContent = {
            Text(
                text = route.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                autoSize = TextAutoSize.StepBased(
                    minFontSize = 11.sp,
                    maxFontSize = 15.sp,
                    stepSize = 0.5.sp,
                ),
            )
        },
        supportingContent = route.details()?.let { details -> { Text(text = details) } },
        leadingContent = {
            val trailSymbol = route.jelSymbol?.toTrailSymbol()
            if (trailSymbol != null) {
                TrailSymbolInfo(
                    trailSymbol = trailSymbol,
                    onClick = onSymbolClick,
                    icon = { TrailRouteSign(route) },
                ) {
                    TrailRouteSign(route)
                }
            } else {
                TrailRouteSign(route)
            }
        },
        colors = ListItemDefaults.colors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
        ),
        modifier = Modifier
            .padding(horizontal = Dimens.Small)
            .clip(MaterialTheme.shapes.large)
            .semantics { selected = isSelected }
            .testTagAsResourceId(TestTags.HIKING_TRAILS_ROUTE_ROW)
            .clickable(onClick = onClick),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TrailSymbolInfo(
    trailSymbol: TrailSymbol,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    sign: @Composable () -> Unit,
) {
    val tooltipState = rememberTooltipState(isPersistent = true)
    val coroutineScope = rememberCoroutineScope()
    InfoTooltipBox(
        title = mokoString(trailSymbol.title),
        text = mokoString(trailSymbol.descriptionRes),
        tooltipState = tooltipState,
        tooltipModifier = Modifier.testTagAsResourceId(TestTags.HIKING_TRAILS_SYMBOL_TOOLTIP),
        icon = icon,
    ) {
        val description = mokoString(SharedRes.strings.hiking_trails_a11y_symbol_info)
        Box(
            modifier = Modifier
                .clickable(
                    interactionSource = null,
                    indication = ripple(bounded = false, radius = SignWidth * 0.75f),
                    role = Role.Button,
                ) {
                    onClick()
                    coroutineScope.launch { tooltipState.show() }
                }
                .semantics { contentDescription = description }
                .testTagAsResourceId(TestTags.HIKING_TRAILS_SYMBOL_BUTTON),
        ) {
            sign()
        }
    }
}

@Composable
private fun TrailRouteSign(route: TrailRoute) {
    val modifier = Modifier.size(width = SignWidth, height = 27.dp)
    val icon = route.jelSymbol?.icon
    if (icon != null) {
        Image(
            painter = painterResource(icon.drawableResId),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .background(Color.White)
                .border(1.5.dp, Color.Black),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(Color(HikingVectorStyle.unknownJelColor(route.jel.orEmpty()))),
            )
        }
    }
}

@Composable
private fun TrailRoute.details() =
    if (continuesAbroad) {
        buildAnnotatedString { append(mokoString(SharedRes.strings.hiking_trails_continues_abroad)) }
    } else {
        toLengthText()?.let { length ->
            val label = mokoString(SharedRes.strings.hiking_trails_length)
            buildAnnotatedString {
                append("$label ")
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(length) }
            }
        }
    }

private val SignWidth = 32.dp

// The row's outer padding, the list item's start padding, the sign and the gap to the text
private val SignDividerInset = Dimens.Small + Dimens.Large + SignWidth + Dimens.Large

private val previewRoutes = listOf(
    TrailRoute(
        id = 1,
        jel = "k",
        jelSymbol = JelSymbol.K,
        name = "Országos Kéktúra 11. Dobogókő – Piliscsaba",
        length = 22.1.kilometers,
        continuesAbroad = false,
    ),
    TrailRoute(
        id = 2,
        jel = "z+",
        jelSymbol = JelSymbol.ZP,
        name = "Z+ (Pilisszentkereszt – Dobogókő)",
        length = 4.3.kilometers,
        continuesAbroad = false,
    ),
    TrailRoute(
        id = 3,
        jel = "stm",
        jelSymbol = JelSymbol.STM,
        name = "Via Sancti Martini",
        length = null,
        continuesAbroad = true,
    ),
    TrailRoute(id = 4, jel = "+", jelSymbol = null, name = "+", length = null, continuesAbroad = false),
)

@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO, name = "Light Mode")
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun HikingTrailsBottomSheetPreview() {
    HuKiTheme {
        HikingTrailsBottomSheet(
            routes = previewRoutes,
            selectedRouteId = 2,
            onRouteClick = {},
            onSymbolClick = {},
            onCloseClick = {},
        )
    }
}
