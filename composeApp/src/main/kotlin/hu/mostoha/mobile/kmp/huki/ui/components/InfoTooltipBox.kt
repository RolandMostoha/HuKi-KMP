package hu.mostoha.mobile.kmp.huki.ui.components

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RichTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoTooltipBox(
    title: String,
    text: String,
    tooltipState: TooltipState,
    modifier: Modifier = Modifier,
    tooltipModifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
        tooltip = {
            RichTooltip(
                shape = RoundedCornerShape(Dimens.Large),
                colors = TooltipDefaults.richTooltipColors(containerColor = MaterialTheme.colorScheme.surface),
                tonalElevation = 0.dp,
                shadowElevation = Dimens.ExtraSmall,
                modifier = tooltipModifier,
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Dimens.SmallMedium),
                    ) {
                        icon?.invoke()
                        Text(title)
                    }
                },
                action = action,
            ) {
                Text(text)
            }
        },
        state = tooltipState,
        modifier = modifier,
        focusable = true,
        hasAction = action != null,
        content = content,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_NO, name = "Light Mode")
@Preview(showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES, name = "Dark Mode")
@Composable
private fun InfoTooltipBoxPreview() {
    HuKiTheme {
        val tooltipState = rememberTooltipState(isPersistent = true)
        LaunchedEffect(Unit) { tooltipState.show() }
        Box(modifier = Modifier.padding(top = 160.dp, start = Dimens.Large)) {
            InfoTooltipBox(
                title = "Triangle",
                text = "High point, hilltop, peak, natural viewpoint.",
                tooltipState = tooltipState,
                action = { TextButton(onClick = {}) { Text("Trail Symbols") } },
            ) {
                Text("Anchor")
            }
        }
    }
}
