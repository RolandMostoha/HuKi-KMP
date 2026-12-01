package hu.mostoha.mobile.kmp.huki.ui.features.layers

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.providerPillColor
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoString

@Composable
fun LayersItem(
    title: String,
    provider: String,
    @DrawableRes imageRes: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    showCheckmark: Boolean = false,
    onRemoveClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.then(
            if (showCheckmark) {
                Modifier.toggleable(
                    value = selected,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Checkbox,
                    onValueChange = { onClick() },
                )
            } else {
                Modifier.selectable(
                    selected = selected,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.RadioButton,
                    onClick = onClick,
                )
            },
        ),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .padding(Dimens.Small)
                    .widthIn(max = 72.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .indication(interactionSource, ripple())
                    .background(
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent,
                    )
                    .border(
                        width = 2.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(20.dp),
                    ),
            ) {
                Image(
                    painter = painterResource(imageRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                        .clip(RoundedCornerShape(16.dp)),
                )
            }
            LayersCheckmarkBadge(visible = showCheckmark && selected)
            LayersRemoveBadge(
                visible = onRemoveClick != null,
                onClick = { onRemoveClick?.invoke() },
                modifier = Modifier.align(Alignment.BottomStart),
            )
        }
        Box(contentAlignment = Alignment.Center) {
            // Reserves the semibold width, so selecting doesn't resize the item and shift its neighbours
            LayersItemLabel(
                title = title,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .alpha(0f)
                    .clearAndSetSemantics {},
            )
            LayersItemLabel(title = title, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
        }
        LayersProviderPill(text = provider, modifier = Modifier.padding(top = Dimens.ExtraSmall))
    }
}

@Composable
private fun LayersProviderPill(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        modifier = modifier
            .background(providerPillColor, CircleShape)
            .padding(horizontal = Dimens.Small, vertical = 2.dp),
    )
}

@Composable
private fun LayersItemLabel(title: String, fontWeight: FontWeight, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = fontWeight,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

@Composable
private fun LayersCheckmarkBadge(visible: Boolean) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut(),
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.ic_check),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .size(24.dp)
                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                .background(MaterialTheme.colorScheme.primary, CircleShape)
                .padding(4.dp),
        )
    }
}

@Composable
private fun LayersRemoveBadge(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = visible,
        enter = scaleIn() + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = modifier,
    ) {
        val interactionSource = remember { MutableInteractionSource() }
        // The badge sits in the touch target's corner, so the target stays inside the thumbnail, off the title
        Box(
            contentAlignment = Alignment.BottomStart,
            modifier = Modifier
                .size(RemoveBadgeTouchTarget)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
                .testTag(TestTags.LAYERS_ITEM_GPX_REMOVE),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_close),
                contentDescription = mokoString(SharedRes.strings.layers_gpx_a11y_remove),
                tint = mokoColor(SharedRes.colors.errorOnMap),
                modifier = Modifier
                    .size(26.dp)
                    .shadow(elevation = 2.dp, shape = CircleShape)
                    .background(Color.White, CircleShape)
                    .indication(interactionSource, ripple())
                    .padding(6.dp),
            )
        }
    }
}

private val RemoveBadgeTouchTarget = 48.dp

@Preview
@Composable
private fun LayersItemCheckmarkPreview() {
    HuKiTheme {
        LayersItem(
            title = "Hiking Trails",
            provider = "openstreetmap.hu",
            imageRes = SharedRes.images.ic_layers_hiking.drawableResId,
            selected = true,
            showCheckmark = true,
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun LayersItemPreview() {
    HuKiTheme {
        LayersItem(
            title = "Satellite",
            provider = "Mapbox",
            imageRes = SharedRes.images.ic_layers_satellite.drawableResId,
            selected = true,
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun LayersItemRemovablePreview() {
    HuKiTheme {
        LayersItem(
            title = "GPX Layer",
            provider = "Your file",
            imageRes = SharedRes.images.ic_layers_gpx.drawableResId,
            selected = true,
            showCheckmark = true,
            onRemoveClick = {},
            onClick = {},
        )
    }
}
