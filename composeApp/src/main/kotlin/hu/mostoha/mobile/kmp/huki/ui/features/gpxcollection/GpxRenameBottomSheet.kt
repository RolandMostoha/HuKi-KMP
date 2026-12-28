package hu.mostoha.mobile.kmp.huki.ui.features.gpxcollection

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.mapper.toGpxBaseName
import hu.mostoha.mobile.kmp.huki.model.mapper.toGpxFileName
import hu.mostoha.mobile.kmp.huki.ui.components.RenameBottomSheet
import hu.mostoha.mobile.kmp.huki.ui.components.RenameTestTags
import hu.mostoha.mobile.kmp.huki.ui.components.RenameTexts
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString

@Composable
fun GpxRenameBottomSheet(
    fileName: String,
    onDone: (name: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RenameBottomSheet(
        texts = RenameTexts(
            title = mokoString(SharedRes.strings.gpx_collection_rename_title),
            label = mokoString(SharedRes.strings.gpx_collection_rename_name),
            cancel = mokoString(SharedRes.strings.gpx_collection_rename_cancel),
            save = mokoString(SharedRes.strings.gpx_collection_rename_save),
        ),
        testTags = RenameTestTags(
            sheet = TestTags.GPX_COLLECTION_RENAME_SHEET,
            name = TestTags.GPX_COLLECTION_RENAME_NAME,
            done = TestTags.GPX_COLLECTION_RENAME_DONE,
        ),
        initialName = fileName.toGpxBaseName(),
        isNameValid = { it.toGpxFileName() != null },
        onDone = onDone,
        onDismiss = onDismiss,
        modifier = modifier,
    )
}
