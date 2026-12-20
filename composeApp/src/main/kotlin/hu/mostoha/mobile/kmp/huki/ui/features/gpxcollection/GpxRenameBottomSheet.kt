package hu.mostoha.mobile.kmp.huki.ui.features.gpxcollection

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.mapper.toGpxBaseName
import hu.mostoha.mobile.kmp.huki.model.mapper.toGpxFileName
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.secondarySheetColor
import hu.mostoha.mobile.kmp.huki.ui.components.FormSheetHeader
import hu.mostoha.mobile.kmp.huki.ui.components.RoundedTextField
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GpxRenameBottomSheet(
    fileName: String,
    onDone: (name: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = secondarySheetColor,
        dragHandle = null,
        modifier = modifier.testTagAsResourceId(TestTags.GPX_COLLECTION_RENAME_SHEET),
    ) {
        GpxRenameContent(fileName = fileName, onDone = onDone, onCancel = onDismiss)
    }
}

@Composable
private fun GpxRenameContent(
    fileName: String,
    onDone: (name: String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isFocusRequested: Boolean = true,
) {
    val baseName = fileName.toGpxBaseName()
    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(baseName, TextRange(0, baseName.length)))
    }
    val isSaveEnabled = name.text.toGpxFileName() != null
    val focusRequester = remember { FocusRequester() }
    if (isFocusRequested) {
        LaunchedEffect(focusRequester) { focusRequester.requestFocus() }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = Dimens.ExtraLarge),
    ) {
        FormSheetHeader(
            title = mokoString(SharedRes.strings.gpx_collection_rename_title),
            cancelContentDescription = mokoString(SharedRes.strings.gpx_collection_rename_cancel),
            saveText = mokoString(SharedRes.strings.gpx_collection_rename_save),
            onCancel = onCancel,
            onSave = { onDone(name.text) },
            isSaveEnabled = isSaveEnabled,
            modifier = Modifier.padding(start = Dimens.Large, top = Dimens.Large, end = Dimens.Large),
            saveModifier = Modifier.testTagAsResourceId(TestTags.GPX_COLLECTION_RENAME_DONE),
        )
        RoundedTextField(
            value = name,
            onValueChange = { name = it },
            label = mokoString(SharedRes.strings.gpx_collection_rename_name),
            placeholder = baseName,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { if (isSaveEnabled) onDone(name.text) }),
            modifier = Modifier.padding(start = Dimens.Large, top = Dimens.SmallMedium, end = Dimens.Large),
            fieldModifier = Modifier
                .focusRequester(focusRequester)
                .testTagAsResourceId(TestTags.GPX_COLLECTION_RENAME_NAME),
        )
    }
}

@Preview(locale = "hu")
@Composable
private fun GpxRenameContentPreview() {
    HuKiTheme {
        GpxRenameContent(
            fileName = "OKT-15 Rozália téglagyár – Dobogókő.gpx",
            onDone = {},
            onCancel = {},
            isFocusRequested = false,
        )
    }
}
