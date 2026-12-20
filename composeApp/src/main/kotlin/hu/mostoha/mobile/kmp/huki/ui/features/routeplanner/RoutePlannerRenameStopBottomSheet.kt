package hu.mostoha.mobile.kmp.huki.ui.features.routeplanner

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.secondarySheetColor
import hu.mostoha.mobile.kmp.huki.ui.components.FormSheetHeader
import hu.mostoha.mobile.kmp.huki.ui.components.RoundedTextField
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

private const val COMMENT_MIN_LINES = 2
private const val COMMENT_MAX_LINES = 4

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutePlannerRenameStopBottomSheet(
    stopNumber: Int,
    resolvedName: String,
    currentName: String,
    currentComment: String,
    address: String?,
    onDone: (name: String, comment: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = secondarySheetColor,
        dragHandle = null,
        modifier = modifier.testTagAsResourceId(TestTags.ROUTE_PLANNER_RENAME_SHEET),
    ) {
        RoutePlannerRenameStopContent(
            stopNumber = stopNumber,
            resolvedName = resolvedName,
            currentName = currentName,
            currentComment = currentComment,
            address = address,
            onDone = onDone,
            onCancel = onDismiss,
        )
    }
}

@Composable
private fun RoutePlannerRenameStopContent(
    stopNumber: Int,
    resolvedName: String,
    currentName: String,
    currentComment: String,
    address: String?,
    onDone: (name: String, comment: String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var name by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(currentName, TextRange(currentName.length)))
    }
    var comment by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(currentComment, TextRange(currentComment.length)))
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = Dimens.ExtraLarge),
    ) {
        FormSheetHeader(
            title = mokoString(SharedRes.strings.route_planner_rename_title, stopNumber),
            cancelContentDescription = mokoString(SharedRes.strings.route_planner_rename_cancel),
            saveText = mokoString(SharedRes.strings.route_planner_rename_save),
            onCancel = onCancel,
            onSave = { onDone(name.text, comment.text) },
            modifier = Modifier.padding(start = Dimens.Large, top = Dimens.Large, end = Dimens.Large),
            saveModifier = Modifier.testTagAsResourceId(TestTags.ROUTE_PLANNER_RENAME_DONE),
        )
        Column(
            modifier = Modifier.padding(start = Dimens.Large, top = Dimens.SmallMedium, end = Dimens.Large),
            verticalArrangement = Arrangement.spacedBy(Dimens.Large),
        ) {
            RoundedTextField(
                value = name,
                onValueChange = { name = it },
                label = mokoString(SharedRes.strings.route_planner_rename_name),
                placeholder = resolvedName,
                supportingText = address?.let { mokoString(SharedRes.strings.route_planner_rename_address, it) },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onDone(name.text, comment.text) }),
                fieldModifier = Modifier
                    .testTagAsResourceId(TestTags.ROUTE_PLANNER_RENAME_NAME),
            )
            RoundedTextField(
                value = comment,
                onValueChange = { comment = it },
                label = mokoString(SharedRes.strings.route_planner_rename_comment),
                placeholder = mokoString(SharedRes.strings.route_planner_rename_comment_placeholder),
                singleLine = false,
                minLines = COMMENT_MIN_LINES,
                maxLines = COMMENT_MAX_LINES,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                fieldModifier = Modifier.testTagAsResourceId(TestTags.ROUTE_PLANNER_RENAME_COMMENT),
            )
        }
    }
}

@Preview(locale = "hu")
@Composable
private fun RoutePlannerRenameStopContentPreview() {
    HuKiTheme {
        RoutePlannerRenameStopContent(
            stopNumber = 2,
            resolvedName = "Háromkő-hegy",
            currentName = "Háromkő-hegy",
            currentComment = "",
            address = "Háromkő-hegy, Pilisszentkereszt",
            onDone = { _, _ -> },
            onCancel = {},
        )
    }
}
