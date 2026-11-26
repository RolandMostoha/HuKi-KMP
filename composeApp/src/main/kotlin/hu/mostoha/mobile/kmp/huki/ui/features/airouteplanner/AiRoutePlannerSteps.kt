package hu.mostoha.mobile.kmp.huki.ui.features.airouteplanner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.util.mokoString

private const val INACTIVE_STEP_ALPHA = 0.12f
private const val CONNECTOR_ALPHA = 0.22f
private val StepSize = 26.dp
private val ConnectorThickness = 1.5.dp

@Composable
fun AiRoutePlannerSteps(modifier: Modifier = Modifier, activeStep: Int = 0) {
    val steps = listOf(
        mokoString(SharedRes.strings.ai_route_planner_step_describe),
        mokoString(SharedRes.strings.ai_route_planner_step_stops),
        mokoString(SharedRes.strings.ai_route_planner_step_route),
    )
    Row(modifier = modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, label ->
            AiRoutePlannerStep(
                number = index + 1,
                label = label,
                isActive = index == activeStep,
                hasPrevious = index > 0,
                hasNext = index < steps.lastIndex,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AiRoutePlannerStep(
    number: Int,
    label: String,
    isActive: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val connectorColor = primary.copy(alpha = CONNECTOR_ALPHA)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.Small),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepConnector(color = if (hasPrevious) connectorColor else Color.Transparent)
            Box(
                modifier = Modifier
                    .size(StepSize)
                    .background(
                        color = if (isActive) primary else primary.copy(alpha = INACTIVE_STEP_ALPHA),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isActive) MaterialTheme.colorScheme.onPrimary else primary,
                )
            }
            StepConnector(color = if (hasNext) connectorColor else Color.Transparent)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Dimens.ExtraSmall),
        )
    }
}

@Composable
private fun RowScope.StepConnector(color: Color) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(ConnectorThickness)
            .background(color),
    )
}

@Preview(showBackground = true)
@Composable
private fun AiRoutePlannerStepsPreview() {
    HuKiTheme {
        AiRoutePlannerSteps()
    }
}
