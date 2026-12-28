package hu.mostoha.mobile.kmp.huki.ui.features.offlineareas

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.offlineareas.OfflineAreaItem
import hu.mostoha.mobile.kmp.huki.ui.components.RenameBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.components.RenameTestTags
import hu.mostoha.mobile.kmp.huki.ui.components.RenameTexts
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString

@Composable
fun OfflineAreaRenameBottomSheet(
    name: String,
    onDone: (name: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RenameBottomSheet(
        texts = RenameTexts(
            title = mokoString(SharedRes.strings.offline_areas_rename_title),
            label = mokoString(SharedRes.strings.offline_areas_rename_name),
            cancel = mokoString(SharedRes.strings.offline_areas_rename_cancel),
            save = mokoString(SharedRes.strings.offline_areas_rename_save),
        ),
        testTags = RenameTestTags(
            sheet = TestTags.OFFLINE_AREAS_RENAME_SHEET,
            name = TestTags.OFFLINE_AREAS_RENAME_NAME,
            done = TestTags.OFFLINE_AREAS_RENAME_DONE,
        ),
        initialName = name,
        isNameValid = OfflineAreaItem::isValidName,
        onDone = onDone,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}
