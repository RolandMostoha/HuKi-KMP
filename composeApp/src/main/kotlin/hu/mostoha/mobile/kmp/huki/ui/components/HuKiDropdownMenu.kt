package hu.mostoha.mobile.kmp.huki.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.dividerColor

@Composable
fun HuKiDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(Dimens.Large)
    // Material's elevation shadow falls below the menu only, so the menu draws its own on every side, inside
    // a transparent margin of the popup surface that the offset takes back
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = Modifier
            .padding(MenuShadowMargin)
            .dropShadow(shape, MenuAmbientShadow)
            .dropShadow(shape, MenuKeyShadow)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .then(modifier),
        offset = DpOffset(x = offset.x - MenuShadowMargin, y = offset.y - MenuShadowMargin),
        shape = RectangleShape,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        content = content,
    )
}

private val MenuShadowMargin = 12.dp
private val MenuAmbientShadow = Shadow(radius = 6.dp, alpha = 0.1f)
private val MenuKeyShadow = Shadow(radius = 4.dp, offset = DpOffset(x = 0.dp, y = 2.dp), alpha = 0.12f)

@Composable
fun HuKiDropdownMenuItem(
    @DrawableRes iconRes: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    color: Color = Color.Unspecified,
) {
    DropdownMenuItem(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = Dimens.Large,
            end = Dimens.Huge,
            top = Dimens.Medium,
            bottom = Dimens.Medium,
        ),
        text = {
            Column {
                Text(
                    text = title,
                    style = if (subtitle != null) MaterialTheme.typography.bodyLarge else LocalTextStyle.current,
                    color = color,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        leadingIcon = {
            Icon(
                imageVector = ImageVector.vectorResource(iconRes),
                contentDescription = null,
                tint = if (color.isSpecified) color else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        onClick = onClick,
    )
}

@Composable
fun HuKiDropdownMenuDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(vertical = Dimens.Small),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.dividerColor,
    )
}

@Preview(heightDp = 320)
@Composable
private fun HuKiDropdownMenuPreview() {
    HuKiTheme {
        Box {
            HuKiDropdownMenu(
                expanded = true,
                onDismissRequest = {},
                modifier = Modifier.widthIn(max = 320.dp),
            ) {
                HuKiDropdownMenuItem(
                    iconRes = R.drawable.ic_route,
                    title = "Dobogókő kör.gpx",
                    subtitle = "12.4 km · 3h 30m",
                    onClick = {},
                )
                HuKiDropdownMenuDivider()
                HuKiDropdownMenuItem(iconRes = R.drawable.ic_list, title = "Show all", onClick = {})
                HuKiDropdownMenuItem(iconRes = R.drawable.ic_upload_file, title = "Import", onClick = {})
            }
        }
    }
}
