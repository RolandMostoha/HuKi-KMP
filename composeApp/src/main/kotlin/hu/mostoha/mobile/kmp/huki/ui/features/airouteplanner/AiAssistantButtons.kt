package hu.mostoha.mobile.kmp.huki.ui.features.airouteplanner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.LocalIsDarkTheme
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiTextFieldDefaults
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

private val AssistantButtonHeight = 52.dp
private const val BLOSSOM_CLEAR_SPACE_SCALE = 2f

@Composable
fun AiAssistantButtons(
    isChatGptInstalled: Boolean,
    isGeminiInstalled: Boolean,
    onChatGptClicked: () -> Unit,
    onGeminiClicked: () -> Unit,
    onCopyPromptClicked: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SmallMedium)) {
            AssistantButton(
                onClick = onChatGptClicked,
                testTag = TestTags.AI_ROUTE_PLANNER_CHATGPT_BUTTON,
                modifier = Modifier.weight(1f),
            ) {
                ChatGptLogo(modifier = Modifier.size(Dimens.IconSmall))
                AssistantLabel(text = mokoString(SharedRes.strings.ai_route_planner_chatgpt))
                if (!isChatGptInstalled) WebLabel()
            }
            AssistantButton(
                onClick = onGeminiClicked,
                testTag = TestTags.AI_ROUTE_PLANNER_GEMINI_BUTTON,
                modifier = Modifier.weight(1f),
            ) {
                Image(
                    painter = painterResource(SharedRes.images.ic_logo_gemini.drawableResId),
                    contentDescription = null,
                    modifier = Modifier.size(Dimens.IconSmall),
                )
                AssistantLabel(text = mokoString(SharedRes.strings.ai_route_planner_gemini))
                if (!isGeminiInstalled) WebLabel()
            }
        }
        TextButton(
            onClick = onCopyPromptClicked,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Dimens.ExtraSmall)
                .testTagAsResourceId(TestTags.AI_ROUTE_PLANNER_COPY_PROMPT),
        ) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_content_copy),
                contentDescription = null,
                modifier = Modifier.size(Dimens.IconExtraSmall),
            )
            Text(
                text = mokoString(SharedRes.strings.ai_route_planner_copy_prompt),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = Dimens.SmallMedium),
            )
        }
        Text(
            text = mokoString(SharedRes.strings.ai_route_planner_app_needed),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.Large),
        )
    }
}

@Composable
private fun AssistantButton(
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        border = BorderStroke(1.dp, HuKiTextFieldDefaults.outlineColor),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = modifier
            .height(AssistantButtonHeight)
            .testTagAsResourceId(testTag),
        content = content,
    )
}

@Composable
private fun WebLabel() {
    Text(
        text = mokoString(SharedRes.strings.ai_route_planner_web),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = Dimens.ExtraSmall),
    )
}

@Composable
private fun AssistantLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = Dimens.SmallMedium),
    )
}

@Preview(showBackground = true)
@Composable
private fun AiAssistantButtonsPreview() {
    HuKiTheme {
        AiAssistantButtons(
            isChatGptInstalled = true,
            isGeminiInstalled = false,
            onChatGptClicked = {},
            onGeminiClicked = {},
            onCopyPromptClicked = {},
        )
    }
}

/**
 * OpenAI's Blossom exactly as published, its black or white file by theme, never tinted. The file keeps clear space
 * around the mark (half of its width), so it is drawn larger than its slot to match the other icons.
 */
@Composable
fun ChatGptLogo(modifier: Modifier = Modifier) {
    val logo = if (LocalIsDarkTheme.current) {
        SharedRes.images.ic_logo_chatgpt_white
    } else {
        SharedRes.images.ic_logo_chatgpt_black
    }
    Image(
        painter = painterResource(logo.drawableResId),
        contentDescription = null,
        modifier = modifier.scale(BLOSSOM_CLEAR_SPACE_SCALE),
    )
}
