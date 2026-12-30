package hu.mostoha.mobile.kmp.huki.ui.components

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
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.secondarySheetColor
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RenameBottomSheet(
    texts: RenameTexts,
    testTags: RenameTestTags,
    initialName: String,
    isNameValid: (String) -> Boolean,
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
        modifier = modifier.testTagAsResourceId(testTags.sheet),
    ) {
        RenameContent(
            texts = texts,
            testTags = testTags,
            initialName = initialName,
            isNameValid = isNameValid,
            onDone = onDone,
            onCancel = onDismiss,
        )
    }
}

data class RenameTexts(
    val title: String,
    val label: String,
    val cancel: String,
    val save: String,
)

data class RenameTestTags(
    val sheet: String,
    val name: String,
    val done: String,
)

@Composable
private fun RenameContent(
    texts: RenameTexts,
    testTags: RenameTestTags,
    initialName: String,
    isNameValid: (String) -> Boolean,
    onDone: (name: String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    isFocusRequested: Boolean = true,
) {
    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initialName, TextRange(0, initialName.length)))
    }
    val isSaveEnabled = isNameValid(name.text)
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
            title = texts.title,
            cancelContentDescription = texts.cancel,
            saveText = texts.save,
            onCancel = onCancel,
            onSave = { onDone(name.text) },
            isSaveEnabled = isSaveEnabled,
            modifier = Modifier.padding(start = Dimens.Large, top = Dimens.Large, end = Dimens.Large),
            saveModifier = Modifier.testTagAsResourceId(testTags.done),
        )
        RoundedTextField(
            value = name,
            onValueChange = { name = it },
            label = texts.label,
            placeholder = initialName,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { if (isSaveEnabled) onDone(name.text) }),
            modifier = Modifier.padding(start = Dimens.Large, top = Dimens.SmallMedium, end = Dimens.Large),
            fieldModifier = Modifier
                .focusRequester(focusRequester)
                .testTagAsResourceId(testTags.name),
        )
    }
}

@Preview(locale = "hu")
@Composable
private fun RenameContentPreview() {
    HuKiTheme {
        RenameContent(
            texts = RenameTexts(
                title = mokoString(SharedRes.strings.offline_areas_rename_title),
                label = mokoString(SharedRes.strings.offline_areas_rename_name),
                cancel = mokoString(SharedRes.strings.offline_areas_rename_cancel),
                save = mokoString(SharedRes.strings.offline_areas_rename_save),
            ),
            testTags = RenameTestTags(sheet = "", name = "", done = ""),
            initialName = "Pilisszentkereszt",
            isNameValid = { it.isNotBlank() },
            onDone = {},
            onCancel = {},
            isFocusRequested = false,
        )
    }
}
