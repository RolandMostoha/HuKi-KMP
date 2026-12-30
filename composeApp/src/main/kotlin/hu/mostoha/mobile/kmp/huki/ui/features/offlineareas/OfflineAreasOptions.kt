package hu.mostoha.mobile.kmp.huki.ui.features.offlineareas

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiAlertDialog
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiDropdownMenu
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiDropdownMenuItem
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

@Composable
fun NewOfflineAreaFab(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.testTag(TestTags.OFFLINE_AREAS_OPTION_NEW_AREA),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.ic_add),
            contentDescription = mokoString(SharedRes.strings.offline_areas_option_new_area),
        )
    }
}

@Composable
fun OfflineAreasOptionsMenu(
    canDeleteAll: Boolean,
    onGuideClick: () -> Unit,
    onDeleteAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(TestTags.OFFLINE_AREAS_OPTIONS_BUTTON),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_more_vert),
                contentDescription = mokoString(SharedRes.strings.offline_areas_a11y_options),
            )
        }
        HuKiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            HuKiDropdownMenuItem(
                iconRes = R.drawable.ic_help,
                title = mokoString(SharedRes.strings.offline_areas_option_guide),
                onClick = {
                    isExpanded = false
                    onGuideClick()
                },
                modifier = Modifier.testTagAsResourceId(TestTags.OFFLINE_AREAS_OPTION_GUIDE),
            )
            if (canDeleteAll) {
                HuKiDropdownMenuItem(
                    iconRes = R.drawable.ic_delete_sweep,
                    title = mokoString(SharedRes.strings.offline_areas_option_delete_all),
                    color = mokoColor(SharedRes.colors.error),
                    onClick = {
                        isExpanded = false
                        onDeleteAllClick()
                    },
                    modifier = Modifier.testTagAsResourceId(TestTags.OFFLINE_AREAS_OPTION_DELETE_ALL),
                )
            }
        }
    }
}

@Composable
fun OfflineAreasDeleteAllDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    HuKiAlertDialog(
        title = mokoString(SharedRes.strings.offline_areas_delete_all_dialog_title),
        message = mokoString(SharedRes.strings.offline_areas_delete_all_dialog_message),
        confirmText = mokoString(SharedRes.strings.offline_areas_action_delete),
        dismissText = mokoString(SharedRes.strings.gpx_collection_delete_dialog_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        confirmTestTag = TestTags.OFFLINE_AREAS_DELETE_ALL_DIALOG_CONFIRM_BUTTON,
    )
}

@Preview
@Composable
private fun NewOfflineAreaFabPreview() {
    HuKiTheme {
        NewOfflineAreaFab(onClick = {})
    }
}

@Preview
@Composable
private fun OfflineAreasDeleteAllDialogPreview() {
    HuKiTheme {
        OfflineAreasDeleteAllDialog(onConfirm = {}, onDismiss = {})
    }
}
