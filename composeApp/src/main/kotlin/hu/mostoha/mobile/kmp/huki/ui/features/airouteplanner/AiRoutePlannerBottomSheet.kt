package hu.mostoha.mobile.kmp.huki.ui.features.airouteplanner

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Velocity
import androidx.lifecycle.compose.LifecycleResumeEffect
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.AiAssistant
import hu.mostoha.mobile.kmp.huki.model.domain.AiRouteIdea
import hu.mostoha.mobile.kmp.huki.model.domain.byGroup
import hu.mostoha.mobile.kmp.huki.model.domain.toggle
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.dividerColor
import hu.mostoha.mobile.kmp.huki.ui.components.DragHandle
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.isAiAssistantInstalled
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.resolveMoko
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

/**
 * Keeps the leftover scroll and fling of the content from dragging the sheet closed, only the header drags it.
 */
private val ConsumeOverscrollConnection = object : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        available.copy(x = 0f)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity = available.copy(x = 0f)
}

private const val GUIDE_EXIT_OFFSET_DIVISOR = 3

private val AiRouteIdeasSaver = listSaver<Set<AiRouteIdea>, String>(
    save = { ideas -> ideas.map { it.name } },
    restore = { names -> names.map(AiRouteIdea::valueOf).toSet() },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiRoutePlannerBottomSheet(
    sheetState: SheetState,
    onAssistantClicked: (assistant: AiAssistant, request: String, isAppInstalled: Boolean) -> Unit,
    onCopyPromptClicked: (request: String) -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier
            .statusBarsPadding()
            .padding(top = Dimens.Large),
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
        dragHandle = {
            DragHandle(
                modifier = Modifier.padding(top = Dimens.Small),
                verticalPadding = Dimens.SmallMedium,
            )
        },
    ) {
        var description by rememberSaveable { mutableStateOf("") }
        var missingDescriptionAttempts by rememberSaveable { mutableIntStateOf(0) }
        var isIdeasExpanded by rememberSaveable { mutableStateOf(false) }
        var isGuideVisible by rememberSaveable { mutableStateOf(false) }
        var selectedIdeas by rememberSaveable(stateSaver = AiRouteIdeasSaver) { mutableStateOf(emptySet()) }
        val context = LocalContext.current
        var installedAssistants by remember { mutableStateOf(context.installedAiAssistants()) }
        LifecycleResumeEffect(Unit) {
            installedAssistants = context.installedAiAssistants()
            onPauseOrDispose {}
        }
        val example = mokoString(SharedRes.strings.ai_route_planner_input_example)
        val withRequestFor = { onRequest: (String) -> Unit ->
            if (description.isBlank() && selectedIdeas.isEmpty()) {
                missingDescriptionAttempts++
            } else {
                onRequest(context.buildAiRouteRequest(description, selectedIdeas))
            }
        }
        val openAssistant = { assistant: AiAssistant ->
            withRequestFor { onAssistantClicked(assistant, it, assistant in installedAssistants) }
        }
        BackHandler(enabled = isGuideVisible) { isGuideVisible = false }
        AnimatedContent(
            targetState = isGuideVisible,
            transitionSpec = { guidePageTransition(isOpening = targetState) },
            label = "AiRoutePlannerGuide",
        ) { isGuide ->
            if (isGuide) {
                AiRoutePlannerGuidePage(
                    onBackClicked = { isGuideVisible = false },
                    contentModifier = Modifier.nestedScroll(ConsumeOverscrollConnection),
                )
            } else {
                AiRoutePlannerContent(
                    description = description,
                    missingDescriptionAttempts = missingDescriptionAttempts,
                    onDescriptionChanged = {
                        description = it
                        if (it.isNotBlank()) missingDescriptionAttempts = 0
                    },
                    onPasteExampleClicked = {
                        description = example
                        missingDescriptionAttempts = 0
                    },
                    isIdeasExpanded = isIdeasExpanded,
                    selectedIdeas = selectedIdeas,
                    onIdeasToggleClicked = { isIdeasExpanded = !isIdeasExpanded },
                    onIdeaClicked = {
                        selectedIdeas = selectedIdeas.toggle(it)
                        missingDescriptionAttempts = 0
                    },
                    installedAssistants = installedAssistants,
                    onChatGptClicked = { openAssistant(AiAssistant.CHATGPT) },
                    onGeminiClicked = { openAssistant(AiAssistant.GEMINI) },
                    onCopyPromptClicked = { withRequestFor(onCopyPromptClicked) },
                    onGuideClicked = { isGuideVisible = true },
                    onDismissRequest = onDismissRequest,
                )
            }
        }
    }
}

@Composable
private fun AiRoutePlannerContent(
    description: String,
    missingDescriptionAttempts: Int,
    onDescriptionChanged: (String) -> Unit,
    onPasteExampleClicked: () -> Unit,
    isIdeasExpanded: Boolean,
    selectedIdeas: Set<AiRouteIdea>,
    onIdeasToggleClicked: () -> Unit,
    onIdeaClicked: (AiRouteIdea) -> Unit,
    installedAssistants: Set<AiAssistant>,
    onChatGptClicked: () -> Unit,
    onGeminiClicked: () -> Unit,
    onCopyPromptClicked: () -> Unit,
    onGuideClicked: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .testTagAsResourceId(TestTags.AI_ROUTE_PLANNER_SHEET),
    ) {
        AiRoutePlannerSheetHeader(
            title = mokoString(SharedRes.strings.ai_route_planner_title),
            leadingAction = {
                AiRoutePlannerHeaderButton(
                    iconRes = R.drawable.ic_help,
                    contentDescription = mokoString(SharedRes.strings.ai_route_planner_guide_title),
                    testTag = TestTags.AI_ROUTE_PLANNER_GUIDE_BUTTON,
                    onClick = onGuideClicked,
                )
            },
            trailingAction = {
                AiRoutePlannerHeaderButton(
                    iconRes = R.drawable.ic_close,
                    contentDescription = mokoString(SharedRes.strings.a11y_close),
                    testTag = TestTags.AI_ROUTE_PLANNER_CLOSE_BUTTON,
                    onClick = onDismissRequest,
                )
            },
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .nestedScroll(ConsumeOverscrollConnection)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.Large, vertical = Dimens.Large),
        ) {
            AiRoutePlannerSteps(modifier = Modifier.padding(bottom = Dimens.ExtraLarge))
            AiRoutePlannerInputCard(
                description = description,
                onDescriptionChanged = onDescriptionChanged,
                onPasteExampleClicked = onPasteExampleClicked,
                onClearClicked = { onDescriptionChanged("") },
                missingDescriptionAttempts = missingDescriptionAttempts,
            )
            AnimatedVisibility(visible = missingDescriptionAttempts > 0) {
                DescriptionMissingHint(modifier = Modifier.padding(start = Dimens.Small, top = Dimens.SmallMedium))
            }
            AiRouteIdeas(
                isExpanded = isIdeasExpanded,
                selectedIdeas = selectedIdeas,
                onToggleClicked = onIdeasToggleClicked,
                onIdeaClicked = onIdeaClicked,
                modifier = Modifier.padding(top = Dimens.Small),
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.dividerColor)
        AiAssistantButtons(
            isChatGptInstalled = AiAssistant.CHATGPT in installedAssistants,
            isGeminiInstalled = AiAssistant.GEMINI in installedAssistants,
            onChatGptClicked = onChatGptClicked,
            onGeminiClicked = onGeminiClicked,
            onCopyPromptClicked = onCopyPromptClicked,
            modifier = Modifier
                .navigationBarsPadding()
                .padding(all = Dimens.Large),
        )
    }
}

@Composable
fun AiRoutePlannerSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    leadingAction: (@Composable () -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.Large),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(Dimens.HeaderActionSize), contentAlignment = Alignment.Center) {
            leadingAction?.invoke()
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = Dimens.SmallMedium),
        )
        Box(modifier = Modifier.size(Dimens.HeaderActionSize), contentAlignment = Alignment.Center) {
            trailingAction?.invoke()
        }
    }
}

@Composable
fun AiRoutePlannerHeaderButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.testTagAsResourceId(testTag),
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(iconRes),
            contentDescription = contentDescription,
        )
    }
}

@Composable
private fun DescriptionMissingHint(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.Small),
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.ic_info),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(Dimens.IconExtraSmall),
        )
        Text(
            text = mokoString(SharedRes.strings.ai_route_planner_description_missing),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Preview(heightDp = 800)
@Composable
private fun AiRoutePlannerContentPreview() {
    HuKiTheme {
        AiRoutePlannerContent(
            description = "",
            missingDescriptionAttempts = 1,
            onDescriptionChanged = {},
            onPasteExampleClicked = {},
            isIdeasExpanded = false,
            selectedIdeas = emptySet(),
            onIdeasToggleClicked = {},
            onIdeaClicked = {},
            installedAssistants = setOf(AiAssistant.CHATGPT),
            onChatGptClicked = {},
            onGeminiClicked = {},
            onCopyPromptClicked = {},
            onGuideClicked = {},
            onDismissRequest = {},
        )
    }
}

@Preview(heightDp = 800)
@Composable
private fun AiRoutePlannerContentFilledPreview() {
    HuKiTheme {
        AiRoutePlannerContent(
            description = mokoString(SharedRes.strings.ai_route_planner_input_example),
            missingDescriptionAttempts = 0,
            onDescriptionChanged = {},
            onPasteExampleClicked = {},
            isIdeasExpanded = false,
            selectedIdeas = emptySet(),
            onIdeasToggleClicked = {},
            onIdeaClicked = {},
            installedAssistants = setOf(AiAssistant.CHATGPT),
            onChatGptClicked = {},
            onGeminiClicked = {},
            onCopyPromptClicked = {},
            onGuideClicked = {},
            onDismissRequest = {},
        )
    }
}

/**
 * The user's description, then one line per idea group in the app language, e.g. "Nehézség: Könnyű".
 */
private fun Context.buildAiRouteRequest(description: String, ideas: Set<AiRouteIdea>): String {
    val ideaLines = ideas.byGroup().map { (group, groupIdeas) ->
        "${resolveMoko(group.title)}: ${groupIdeas.joinToString { resolveMoko(it.label) }}"
    }
    return listOf(description.trim(), ideaLines.joinToString("\n")).filter { it.isNotEmpty() }.joinToString("\n\n")
}

private fun guidePageTransition(isOpening: Boolean): ContentTransform {
    val direction = if (isOpening) 1 else -1
    return (slideInHorizontally { width -> direction * width } + fadeIn()) togetherWith
        (slideOutHorizontally { width -> -direction * width / GUIDE_EXIT_OFFSET_DIVISOR } + fadeOut())
}

private fun Context.installedAiAssistants(): Set<AiAssistant> =
    AiAssistant.entries.filter { isAiAssistantInstalled(it) }.toSet()
