package hu.mostoha.mobile.kmp.huki.ui.components

import android.content.res.Configuration
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.ColorResource
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.StatusBannerType
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.withNightMode
import hu.mostoha.mobile.kmp.huki.util.toComposeColor
import kotlinx.coroutines.launch

private val IconContainerSize = 36.dp
private val IconSize = 20.dp
private val CloseButtonSize = 32.dp
private val CloseIconSize = 18.dp
private val DismissDragDistance = 32.dp
private val StatusIconBorderWidth = 1.dp
private const val ACTION_CONTAINER_ALPHA = 0.18f
private const val STATUS_ICON_CONTAINER_ALPHA = 0.25f
private const val STATUS_ICON_BORDER_ALPHA = 0.35f
private const val BANNER_BORDER_ALPHA = 0.12f
private val BannerContainerColor = Color(0xEB1C1F1D)
private val BannerContentColor = Color.White

data class StatusBannerAction(
    val text: String,
    val testTag: String,
    val onClick: () -> Unit,
)

@Composable
fun StatusBanner(
    @DrawableRes iconResId: Int,
    title: String,
    subtitle: String,
    closeContentDescription: String,
    closeTestTag: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    action: StatusBannerAction? = null,
    type: StatusBannerType = StatusBannerType.NEUTRAL,
) {
    val iconColors = type.iconColors()
    val coroutineScope = rememberCoroutineScope()
    val offsetY = remember { Animatable(0f) }
    val dismissDistance = with(LocalDensity.current) { DismissDragDistance.toPx() }
    Surface(
        modifier = modifier
            .graphicsLayer { translationY = offsetY.value }
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta ->
                    coroutineScope.launch { offsetY.snapTo((offsetY.value + delta).coerceAtMost(0f)) }
                },
                onDragStopped = {
                    if (offsetY.value < -dismissDistance) onClose() else offsetY.animateTo(0f)
                },
            )
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.extraLarge,
        color = BannerContainerColor,
        contentColor = BannerContentColor,
        border = BorderStroke(StatusIconBorderWidth, BannerContentColor.copy(alpha = BANNER_BORDER_ALPHA)),
    ) {
        Column(
            modifier = Modifier
                .then(onClick?.let { Modifier.clickable(onClickLabel = onClickLabel, onClick = it) } ?: Modifier)
                .padding(
                    start = Dimens.Large,
                    top = Dimens.Large,
                    end = Dimens.Medium,
                    bottom = Dimens.Large,
                ),
            verticalArrangement = Arrangement.spacedBy(Dimens.SmallMedium),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.MediumLarge),
            ) {
                Surface(
                    shape = CircleShape,
                    color = iconColors.container,
                    contentColor = iconColors.content,
                    border = iconColors.border?.let { BorderStroke(StatusIconBorderWidth, it) },
                    modifier = Modifier.size(IconContainerSize),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = ImageVector.vectorResource(iconResId),
                            contentDescription = null,
                            modifier = Modifier.size(IconSize),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .size(CloseButtonSize)
                        .testTag(closeTestTag),
                ) {
                    Icon(
                        imageVector = ImageVector.vectorResource(R.drawable.ic_close),
                        contentDescription = closeContentDescription,
                        modifier = Modifier.size(CloseIconSize),
                    )
                }
            }
            action?.let {
                Button(
                    onClick = it.onClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BannerContentColor.copy(alpha = ACTION_CONTAINER_ALPHA),
                        contentColor = BannerContentColor,
                    ),
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(end = Dimens.Small)
                        .testTag(it.testTag),
                ) {
                    Text(text = it.text)
                }
            }
        }
    }
}

private data class StatusBannerIconColors(
    val container: Color,
    val content: Color,
    val border: Color? = null,
)

@Composable
private fun StatusBannerType.iconColors(): StatusBannerIconColors {
    val context = LocalContext.current
    val darkContext = remember(context) { context.withNightMode(isDarkTheme = true) }
    fun colors(status: ColorResource): StatusBannerIconColors {
        val color = status.toComposeColor(darkContext)
        return StatusBannerIconColors(
            container = color.copy(alpha = STATUS_ICON_CONTAINER_ALPHA),
            content = color,
            border = color.copy(alpha = STATUS_ICON_BORDER_ALPHA),
        )
    }
    return when (this) {
        StatusBannerType.NEUTRAL -> StatusBannerIconColors(
            container = BannerContentColor.copy(alpha = ACTION_CONTAINER_ALPHA),
            content = BannerContentColor,
        )
        StatusBannerType.WARNING -> colors(SharedRes.colors.warning)
        StatusBannerType.SUCCESS -> colors(SharedRes.colors.success)
        StatusBannerType.INFO -> colors(SharedRes.colors.info)
        StatusBannerType.ERROR -> colors(SharedRes.colors.error)
    }
}

@Preview
@Composable
private fun StatusBannerTypesPreview() {
    HuKiTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(Dimens.SmallMedium),
            modifier = Modifier.padding(Dimens.Large),
        ) {
            StatusBannerType.entries.forEach { type ->
                StatusBanner(
                    iconResId = R.drawable.ic_download,
                    title = type.name,
                    subtitle = "Click to continue the download",
                    closeContentDescription = "Close",
                    closeTestTag = "",
                    onClose = {},
                    type = type,
                )
            }
        }
    }
}

@Preview(locale = "hu")
@Composable
private fun StatusBannerPreview() {
    HuKiTheme {
        StatusBanner(
            iconResId = R.drawable.ic_download,
            title = "Befejezetlen offline terület",
            subtitle = "Pilis kör",
            closeContentDescription = "Bezárás",
            closeTestTag = "",
            onClose = {},
            onClick = {},
            action = StatusBannerAction(
                text = "Folytatás",
                testTag = "",
                onClick = {},
            ),
            modifier = Modifier.padding(Dimens.Large),
        )
    }
}

@Preview(locale = "en", uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun StatusBannerDarkPreview() {
    HuKiTheme {
        StatusBanner(
            iconResId = R.drawable.ic_download,
            title = "2 unfinished offline areas",
            subtitle = "Pilis loop, Börzsöny ridge walk from Királyrét to Nagy-Hideg-hegy",
            closeContentDescription = "Close",
            closeTestTag = "",
            onClose = {},
            action = StatusBannerAction(
                text = "Continue",
                testTag = "",
                onClick = {},
            ),
            modifier = Modifier.padding(Dimens.Large),
        )
    }
}
