package hu.mostoha.mobile.kmp.huki.ui.features.gpxcollection

import androidx.compose.runtime.Composable
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiAlertDialog
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString

@Composable
internal fun DeleteConfirmDialog(fileName: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    HuKiAlertDialog(
        title = mokoString(SharedRes.strings.gpx_collection_delete_dialog_title),
        message = mokoString(SharedRes.strings.gpx_collection_delete_dialog_message, fileName),
        confirmText = mokoString(SharedRes.strings.gpx_collection_action_delete),
        dismissText = mokoString(SharedRes.strings.gpx_collection_delete_dialog_cancel),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        confirmTestTag = TestTags.GPX_COLLECTION_DELETE_DIALOG_CONFIRM_BUTTON,
    )
}
