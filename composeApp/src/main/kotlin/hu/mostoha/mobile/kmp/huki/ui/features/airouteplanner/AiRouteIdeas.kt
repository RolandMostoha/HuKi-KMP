package hu.mostoha.mobile.kmp.huki.ui.features.airouteplanner

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.android.huki.R
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.model.domain.AiRouteIdea
import hu.mostoha.mobile.kmp.huki.model.domain.AiRouteIdeaGroup
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.ui.components.HuKiTextFieldDefaults
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId

private const val EXPANDED_CHEVRON_ROTATION = 90f

@Composable
fun AiRouteIdeas(
    isExpanded: Boolean,
    selectedIdeas: Set<AiRouteIdea>,
    onToggleClicked: () -> Unit,
    onIdeaClicked: (AiRouteIdea) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        AiRouteIdeasToggle(
            isExpanded = isExpanded,
            selectedCount = selectedIdeas.size,
            onClick = onToggleClicked,
        )
        AnimatedVisibility(visible = isExpanded) {
            Column(
                modifier = Modifier.padding(horizontal = Dimens.ExtraSmall),
                verticalArrangement = Arrangement.spacedBy(Dimens.ExtraSmall),
            ) {
                AiRouteIdeaGroup.entries.forEach { group ->
                    AiRouteIdeaGroupChips(
                        group = group,
                        selectedIdeas = selectedIdeas,
                        onIdeaClicked = onIdeaClicked,
                    )
                }
            }
        }
    }
}

@Composable
private fun AiRouteIdeasToggle(isExpanded: Boolean, selectedCount: Int, onClick: () -> Unit) {
    val chevronRotation by animateFloatAsState(if (isExpanded) EXPANDED_CHEVRON_ROTATION else 0f)
    TextButton(
        onClick = onClick,
        modifier = Modifier.testTagAsResourceId(TestTags.AI_ROUTE_PLANNER_IDEAS_TOGGLE),
    ) {
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.ic_auto_awesome),
            contentDescription = null,
            modifier = Modifier.size(Dimens.IconExtraSmall),
        )
        Text(
            text = if (isExpanded) {
                mokoString(SharedRes.strings.ai_route_planner_ideas_hide)
            } else {
                mokoString(SharedRes.strings.ai_route_planner_help)
            },
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = Dimens.Small),
        )
        if (!isExpanded && selectedCount > 0) {
            Badge(
                containerColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(end = Dimens.Small),
            ) {
                Text(text = selectedCount.toString())
            }
        }
        Icon(
            imageVector = ImageVector.vectorResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            modifier = Modifier
                .size(Dimens.IconExtraSmall)
                .rotate(chevronRotation),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiRouteIdeaGroupChips(
    group: AiRouteIdeaGroup,
    selectedIdeas: Set<AiRouteIdea>,
    onIdeaClicked: (AiRouteIdea) -> Unit,
) {
    Column {
        Text(
            text = mokoString(group.title).uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Dimens.Small)) {
            AiRouteIdea.entries.filter { it.group == group }.forEach { idea ->
                AiRouteIdeaChip(
                    idea = idea,
                    isSelected = idea in selectedIdeas,
                    onClick = { onIdeaClicked(idea) },
                )
            }
        }
    }
}

@Composable
private fun AiRouteIdeaChip(idea: AiRouteIdea, isSelected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = isSelected,
        onClick = onClick,
        label = {
            Text(
                text = mokoString(idea.label),
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            )
        },
        shape = CircleShape,
        border = if (isSelected) null else BorderStroke(1.dp, HuKiTextFieldDefaults.outlineColor),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = MaterialTheme.colorScheme.surface,
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
        ),
        modifier = Modifier.testTagAsResourceId("${TestTags.AI_ROUTE_PLANNER_IDEA}_${idea.name}"),
    )
}

@Preview(showBackground = true)
@Composable
private fun AiRouteIdeasExpandedPreview() {
    HuKiTheme {
        AiRouteIdeas(
            isExpanded = true,
            selectedIdeas = setOf(AiRouteIdea.MODERATE, AiRouteIdea.BY_CAR, AiRouteIdea.SPRING),
            onToggleClicked = {},
            onIdeaClicked = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AiRouteIdeasCollapsedPreview() {
    HuKiTheme {
        AiRouteIdeas(
            isExpanded = false,
            selectedIdeas = setOf(AiRouteIdea.BY_CAR, AiRouteIdea.SPRING),
            onToggleClicked = {},
            onIdeaClicked = {},
        )
    }
}
