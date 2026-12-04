package hu.mostoha.mobile.kmp.huki.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.tooling.preview.Preview
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.util.FeatureFlags
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

@Composable
fun GpxFileOptionsMenu(
    isReplanVisible: Boolean,
    onReplanClick: () -> Unit,
    onRenameClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    initiallyExpanded: Boolean = false,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Box {
        IconButton(
            modifier = modifier.testTag(TestTags.GPX_COLLECTION_ITEM_OPTIONS_BUTTON),
            onClick = { expanded = true },
            colors = IconButtonDefaults.iconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(SharedRes.images.ic_more_vert.drawableResId),
                contentDescription = mokoString(SharedRes.strings.gpx_collection_a11y_options),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        HuKiDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            if (isReplanVisible) {
                HuKiDropdownMenuItem(
                    iconRes = R.drawable.ic_route,
                    title = mokoString(SharedRes.strings.gpx_collection_action_replan),
                    onClick = {
                        expanded = false
                        onReplanClick()
                    },
                    modifier = Modifier.testTagAsResourceId(TestTags.GPX_COLLECTION_ITEM_REPLAN_BUTTON),
                )
            }
            if (FeatureFlags.IS_GPX_RENAME_ENABLED) {
                HuKiDropdownMenuItem(
                    iconRes = SharedRes.images.ic_edit.drawableResId,
                    title = mokoString(SharedRes.strings.gpx_collection_action_rename),
                    onClick = {
                        expanded = false
                        onRenameClick()
                    },
                )
            }
            HuKiDropdownMenuItem(
                iconRes = SharedRes.images.ic_share.drawableResId,
                title = mokoString(SharedRes.strings.gpx_collection_action_share),
                onClick = {
                    expanded = false
                    onShareClick()
                },
            )
            HuKiDropdownMenuItem(
                iconRes = SharedRes.images.ic_delete.drawableResId,
                title = mokoString(SharedRes.strings.gpx_collection_action_delete),
                color = mokoColor(SharedRes.colors.error),
                onClick = {
                    expanded = false
                    onDeleteClick()
                },
                modifier = Modifier.testTagAsResourceId(TestTags.GPX_COLLECTION_ITEM_DELETE_BUTTON),
            )
        }
    }
}

@Preview
@Composable
private fun GpxFileOptionsMenuPreview() {
    HuKiTheme {
        GpxFileOptionsMenu(
            isReplanVisible = true,
            onReplanClick = {},
            onRenameClick = {},
            onShareClick = {},
            onDeleteClick = {},
        )
    }
}

@Preview
@Composable
private fun GpxFileOptionsMenuExpandedPreview() {
    HuKiTheme {
        GpxFileOptionsMenu(
            isReplanVisible = true,
            onReplanClick = {},
            onRenameClick = {},
            onShareClick = {},
            onDeleteClick = {},
            initiallyExpanded = true,
        )
    }
}
