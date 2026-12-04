package hu.mostoha.mobile.kmp.huki.ui.components

import androidx.annotation.DrawableRes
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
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
    content: @Composable ColumnScope.() -> Unit,
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = RoundedCornerShape(Dimens.Large),
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = Dimens.FloatingActionElevation,
        content = content,
    )
}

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
