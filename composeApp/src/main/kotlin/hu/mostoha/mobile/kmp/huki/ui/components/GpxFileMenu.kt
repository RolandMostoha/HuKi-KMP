package hu.mostoha.mobile.kmp.huki.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpOffset
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

@Composable
fun GpxFileMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    isReplanVisible: Boolean,
    isRenameVisible: Boolean,
    onOpenClick: () -> Unit,
    onReplanClick: () -> Unit,
    onRenameClick: () -> Unit,
    onShareClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset.Zero,
) {
    HuKiDropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        offset = offset,
    ) {
        HuKiDropdownMenuItem(
            iconRes = R.drawable.ic_map,
            title = mokoString(SharedRes.strings.gpx_collection_action_open),
            onClick = {
                onDismissRequest()
                onOpenClick()
            },
            modifier = Modifier.testTagAsResourceId(TestTags.GPX_COLLECTION_ITEM_OPEN_BUTTON),
        )
        if (isReplanVisible) {
            HuKiDropdownMenuItem(
                iconRes = R.drawable.ic_route,
                title = mokoString(SharedRes.strings.gpx_collection_action_replan),
                onClick = {
                    onDismissRequest()
                    onReplanClick()
                },
                modifier = Modifier.testTagAsResourceId(TestTags.GPX_COLLECTION_ITEM_REPLAN_BUTTON),
            )
        }
        if (isRenameVisible) {
            HuKiDropdownMenuItem(
                iconRes = SharedRes.images.ic_edit.drawableResId,
                title = mokoString(SharedRes.strings.gpx_collection_action_rename),
                onClick = {
                    onDismissRequest()
                    onRenameClick()
                },
                modifier = Modifier.testTagAsResourceId(TestTags.GPX_COLLECTION_ITEM_RENAME_BUTTON),
            )
        }
        HuKiDropdownMenuItem(
            iconRes = SharedRes.images.ic_share.drawableResId,
            title = mokoString(SharedRes.strings.gpx_collection_action_share),
            onClick = {
                onDismissRequest()
                onShareClick()
            },
        )
        HuKiDropdownMenuItem(
            iconRes = SharedRes.images.ic_delete.drawableResId,
            title = mokoString(SharedRes.strings.gpx_collection_action_delete),
            color = mokoColor(SharedRes.colors.error),
            onClick = {
                onDismissRequest()
                onDeleteClick()
            },
            modifier = Modifier.testTagAsResourceId(TestTags.GPX_COLLECTION_ITEM_DELETE_BUTTON),
        )
    }
}

@Preview
@Composable
private fun GpxFileMenuPreview() {
    HuKiTheme {
        Box {
            GpxFileMenu(
                expanded = true,
                onDismissRequest = {},
                isReplanVisible = true,
                isRenameVisible = true,
                onOpenClick = {},
                onReplanClick = {},
                onRenameClick = {},
                onShareClick = {},
                onDeleteClick = {},
            )
        }
    }
}
