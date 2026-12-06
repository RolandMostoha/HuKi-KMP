package hu.mostoha.mobile.kmp.huki.ui.components

import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme

@Composable
fun AdaptiveButtonRow(modifier: Modifier = Modifier, spacing: Dp = Dimens.Medium, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier) { measurables, constraints ->
        val spacingPx = spacing.roundToPx()
        val count = measurables.size.coerceAtLeast(1)
        // Without a width limit the columns take the widest child's natural width
        val availableWidth = if (constraints.hasBoundedWidth) {
            constraints.maxWidth
        } else {
            (measurables.maxOfOrNull { it.maxIntrinsicWidth(Constraints.Infinity) } ?: 0) * count +
                spacingPx * (count - 1)
        }
        val columnWidth = (availableWidth - spacingPx * (count - 1)) / count
        val fitsInOneRow = measurables.all { it.maxIntrinsicWidth(Constraints.Infinity) <= columnWidth }
        val childWidth = if (fitsInOneRow) columnWidth else availableWidth
        val childHeight = measurables.maxOfOrNull { it.minIntrinsicHeight(childWidth) } ?: 0
        val placeables = measurables.map { it.measure(Constraints.fixed(childWidth, childHeight)) }
        val width = if (fitsInOneRow) childWidth * count + spacingPx * (count - 1) else childWidth
        val height = if (fitsInOneRow) childHeight else (childHeight + spacingPx) * count - spacingPx
        layout(width, height.coerceAtLeast(0)) {
            placeables.forEachIndexed { index, placeable ->
                if (fitsInOneRow) {
                    placeable.place(index * (childWidth + spacingPx), 0)
                } else {
                    placeable.place(0, index * (childHeight + spacingPx))
                }
            }
        }
    }
}

@Preview
@Composable
private fun AdaptiveButtonRowPreview() {
    HuKiTheme {
        AdaptiveButtonRow {
            Button(onClick = {}) { Text("Add new stop") }
            OutlinedButton(onClick = {}) { Text("Round trip") }
        }
    }
}

@Preview(fontScale = 2f)
@Composable
private fun AdaptiveButtonRowLargeFontPreview() {
    HuKiTheme {
        AdaptiveButtonRow {
            Button(onClick = {}) { Text("Add new stop") }
            OutlinedButton(onClick = {}) { Text("Round trip") }
        }
    }
}
