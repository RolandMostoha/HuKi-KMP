package hu.mostoha.mobile.kmp.huki.ui.features.airouteplanner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.icerock.moko.resources.StringResource
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiTextFieldDefaults
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

private const val CONNECTOR_ALPHA = 0.22f
private val GuideStepSize = 32.dp
private val GuideConnectorWidth = 2.dp
private val GuideConfirmHeight = 52.dp

private val GuideSteps = listOf(
    SharedRes.strings.ai_route_planner_step_describe to SharedRes.strings.ai_route_planner_guide_step_describe,
    SharedRes.strings.ai_route_planner_step_stops to SharedRes.strings.ai_route_planner_guide_step_stops,
    SharedRes.strings.ai_route_planner_step_link to SharedRes.strings.ai_route_planner_guide_step_link,
    SharedRes.strings.ai_route_planner_step_route to SharedRes.strings.ai_route_planner_guide_step_route,
)

@Composable
fun AiRoutePlannerGuidePage(
    onBackClicked: () -> Unit,
    modifier: Modifier = Modifier,
    contentModifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTagAsResourceId(TestTags.AI_ROUTE_PLANNER_GUIDE_PAGE),
    ) {
        AiRoutePlannerSheetHeader(
            title = mokoString(SharedRes.strings.ai_route_planner_guide_title),
            leadingAction = {
                AiRoutePlannerHeaderButton(
                    iconRes = R.drawable.ic_back,
                    contentDescription = mokoString(SharedRes.strings.ai_route_planner_guide_a11y_back),
                    testTag = TestTags.AI_ROUTE_PLANNER_GUIDE_BACK_BUTTON,
                    onClick = onBackClicked,
                )
            },
        )
        AiRoutePlannerGuideContent(onConfirmClicked = onBackClicked, modifier = contentModifier.weight(1f))
    }
}

@Composable
private fun AiRoutePlannerGuideContent(onConfirmClicked: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(all = Dimens.Large),
        verticalArrangement = Arrangement.spacedBy(Dimens.ExtraLarge),
    ) {
        GuideRequirementsCard()
        Column {
            GuideSteps.forEachIndexed { index, (title, description) ->
                GuideStep(
                    number = index + 1,
                    title = title,
                    description = description,
                    hasNext = index < GuideSteps.lastIndex,
                )
            }
        }
        Text(
            text = mokoString(SharedRes.strings.ai_route_planner_guide_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.Large),
        )
        Button(
            onClick = onConfirmClicked,
            modifier = Modifier
                .fillMaxWidth()
                .height(GuideConfirmHeight)
                .testTagAsResourceId(TestTags.AI_ROUTE_PLANNER_GUIDE_CONFIRM),
        ) {
            Text(
                text = mokoString(SharedRes.strings.ai_route_planner_guide_confirm),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuideRequirementsCard() {
    Surface(
        shape = HuKiTextFieldDefaults.multiLineShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, HuKiTextFieldDefaults.outlineColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.Large),
            verticalArrangement = Arrangement.spacedBy(Dimens.SmallMedium),
        ) {
            Text(
                text = mokoString(SharedRes.strings.ai_route_planner_guide_requirements_title).uppercase(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = mokoString(SharedRes.strings.ai_route_planner_guide_requirements),
                style = MaterialTheme.typography.bodyMedium,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(Dimens.SmallMedium),
                verticalArrangement = Arrangement.spacedBy(Dimens.SmallMedium),
            ) {
                GuideAssistantPill(text = mokoString(SharedRes.strings.ai_route_planner_chatgpt)) {
                    Icon(
                        imageVector = ImageVector.vectorResource(SharedRes.images.ic_logo_chatgpt.drawableResId),
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.IconExtraSmall),
                    )
                }
                GuideAssistantPill(text = mokoString(SharedRes.strings.ai_route_planner_gemini)) {
                    Image(
                        painter = painterResource(SharedRes.images.ic_logo_gemini.drawableResId),
                        contentDescription = null,
                        modifier = Modifier.size(Dimens.IconExtraSmall),
                    )
                }
                GuideAssistantPill(text = mokoString(SharedRes.strings.ai_route_planner_guide_any_ai), isMuted = true)
            }
        }
    }
}

@Composable
private fun GuideAssistantPill(text: String, isMuted: Boolean = false, icon: (@Composable () -> Unit)? = null) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.MediumLarge, vertical = Dimens.SmallMedium),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.SmallMedium),
        ) {
            icon?.invoke()
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (isMuted) FontWeight.Normal else FontWeight.SemiBold,
                color = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else LocalContentColor.current,
            )
        }
    }
}

@Composable
private fun GuideStep(
    number: Int,
    title: StringResource,
    description: StringResource,
    hasNext: Boolean,
) {
    val primary = MaterialTheme.colorScheme.primary
    Row(
        modifier = Modifier.height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Large),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(GuideStepSize)
                    .background(color = primary, shape = CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
            if (hasNext) {
                Box(
                    modifier = Modifier
                        .padding(vertical = Dimens.Small)
                        .width(GuideConnectorWidth)
                        .fillMaxHeight()
                        .background(primary.copy(alpha = CONNECTOR_ALPHA)),
                )
            }
        }
        Column(
            modifier = Modifier.padding(bottom = if (hasNext) Dimens.ExtraLarge else 0.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.ExtraSmall),
        ) {
            Text(
                text = mokoString(title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = mokoString(description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AiRoutePlannerGuideContentPreview() {
    HuKiTheme {
        AiRoutePlannerGuidePage(onBackClicked = {})
    }
}
