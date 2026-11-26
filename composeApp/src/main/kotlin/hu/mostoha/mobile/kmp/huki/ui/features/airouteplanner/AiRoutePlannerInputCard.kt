package hu.mostoha.mobile.kmp.huki.ui.features.airouteplanner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiTextFieldDefaults
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

private const val DESCRIPTION_MIN_LINES = 4
private const val CLEAR_ICON_ALPHA = 0.5f
private val FocusedBorderWidth = 2.dp
private val UnfocusedBorderWidth = 1.dp

@Composable
fun AiRoutePlannerInputCard(
    description: String,
    onDescriptionChanged: (String) -> Unit,
    onPasteExampleClicked: () -> Unit,
    onClearClicked: () -> Unit,
    modifier: Modifier = Modifier,
    missingDescriptionAttempts: Int = 0,
) {
    val isError = missingDescriptionAttempts > 0
    val keyboardController = LocalSoftwareKeyboardController.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(missingDescriptionAttempts) {
        if (isError) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = HuKiTextFieldDefaults.multiLineShape,
        color = MaterialTheme.colorScheme.surface,
        border = when {
            isError -> BorderStroke(FocusedBorderWidth, MaterialTheme.colorScheme.error)
            isFocused -> BorderStroke(FocusedBorderWidth, MaterialTheme.colorScheme.primary)
            else -> BorderStroke(UnfocusedBorderWidth, HuKiTextFieldDefaults.outlineColor)
        },
    ) {
        Column(modifier = Modifier.padding(bottom = Dimens.ExtraSmall)) {
            OutlinedTextField(
                value = description,
                onValueChange = onDescriptionChanged,
                placeholder = { Text(text = mokoString(SharedRes.strings.ai_route_planner_input_hint)) },
                minLines = DESCRIPTION_MIN_LINES,
                interactionSource = interactionSource,
                colors = HuKiTextFieldDefaults.colors(
                    focusedBorderColor = Color.Transparent,
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTagAsResourceId(TestTags.AI_ROUTE_PLANNER_INPUT),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.Small),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                if (description.isEmpty()) {
                    TextButton(
                        onClick = onPasteExampleClicked,
                        modifier = Modifier.testTagAsResourceId(TestTags.AI_ROUTE_PLANNER_PASTE_EXAMPLE),
                    ) {
                        Text(
                            text = mokoString(SharedRes.strings.ai_route_planner_paste_example),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                } else {
                    IconButton(
                        onClick = onClearClicked,
                        modifier = Modifier.testTagAsResourceId(TestTags.AI_ROUTE_PLANNER_CLEAR_BUTTON),
                    ) {
                        Icon(
                            imageVector = ImageVector.vectorResource(R.drawable.ic_cancel_filled),
                            contentDescription = mokoString(SharedRes.strings.ai_route_planner_a11y_clear),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = CLEAR_ICON_ALPHA),
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun AiRoutePlannerInputCardPreview() {
    HuKiTheme {
        AiRoutePlannerInputCard(
            description = "",
            onDescriptionChanged = {},
            onPasteExampleClicked = {},
            onClearClicked = {},
        )
    }
}
