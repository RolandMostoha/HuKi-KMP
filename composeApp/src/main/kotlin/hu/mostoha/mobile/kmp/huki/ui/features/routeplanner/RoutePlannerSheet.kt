package hu.mostoha.mobile.kmp.huki.ui.features.routeplanner

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.FlingBehavior
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.ScrollScope
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlin.math.roundToInt

/**
 * The tallest the expanded sheet grows before its stop list scrolls: a strip of the map stays visible above it,
 * except in landscape where the height is scarce.
 */
fun routePlannerMaxExpandedHeight(containerHeight: Dp, statusBarInset: Dp, isLandscape: Boolean): Dp =
    containerHeight - statusBarInset - if (isLandscape) 0.dp else Dimens.RoutePlannerMapPeekHeight

private val SheetShape = RoundedCornerShape(topStart = Dimens.ExtraLarge, topEnd = Dimens.ExtraLarge)

/**
 * How far the sheet is between minimized (0) and expanded (1). The content shows its stops by this fraction, so the
 * sheet's top edge stays under the finger instead of the content animating its own height after a release.
 */
@Stable
class RoutePlannerReveal(private val fractionProvider: () -> Float) {
    val fraction: Float
        get() = fractionProvider().coerceIn(0f, 1f)

    /**
     * The height the stop list block takes fully revealed, written by it in its layout pass.
     */
    var revealedHeightPx: Int = 0

    /**
     * The height of what only the minimized sheet shows, written by it in its layout pass.
     */
    var minimizedOnlyHeightPx: Int = 0

    /**
     * The height the content gains from minimized to expanded.
     */
    val expandedDeltaPx: Int
        get() = revealedHeightPx - minimizedOnlyHeightPx

    companion object {
        fun fixed(detent: RoutePlannerDetent) =
            RoutePlannerReveal { if (detent == RoutePlannerDetent.EXPANDED) 1f else 0f }
    }
}

@Composable
fun RoutePlannerSheet(
    detent: RoutePlannerDetent,
    onDetentChange: (RoutePlannerDetent) -> Unit,
    maxExpandedHeight: Dp,
    modifier: Modifier = Modifier,
    aboveSheet: @Composable () -> Unit = {},
    content: @Composable (sheetModifier: Modifier, reveal: RoutePlannerReveal) -> Unit,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val state = remember { AnchoredDraggableState(initialValue = detent) }
        val reveal = remember(state) { RoutePlannerReveal { state.revealFraction() } }
        val interaction = remember { SheetInteraction() }
        LaunchedEffect(detent) {
            if (state.targetValue != detent) {
                state.animateTo(detent)
            }
        }
        LaunchedEffect(state) {
            // The header and footer keep their layout under the finger and switch once the sheet is let go
            snapshotFlow { state.targetValue.takeUnless { interaction.isFingerDown } }
                .filterNotNull()
                .distinctUntilChanged()
                .collect { onDetentChange(it) }
        }
        val baseFlingBehavior = AnchoredDraggableDefaults.flingBehavior(state)
        val flingBehavior = remember(baseFlingBehavior, interaction) {
            object : FlingBehavior {
                override suspend fun ScrollScope.performFling(initialVelocity: Float): Float {
                    val scrollScope = this
                    return interaction.settling {
                        with(baseFlingBehavior) { scrollScope.performFling(initialVelocity) }
                    }
                }
            }
        }
        val sheetTop = remember { mutableFloatStateOf(0f) }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        Box(
            modifier = Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(placeable.width, placeable.height) {
                    placeable.place(x = 0, y = sheetTop.floatValue.roundToInt() - placeable.height)
                }
            },
        ) {
            aboveSheet()
        }
        content(
            Modifier
                .sheetContentLayout(
                    state = state,
                    reveal = reveal,
                    interaction = interaction,
                    sheetTop = sheetTop,
                    containerHeightPx = containerHeightPx,
                )
                .heightIn(max = maxExpandedHeight)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            interaction.isFingerDown = event.changes.any { it.pressed }
                        }
                    }
                }
                .nestedScroll(rememberSheetNestedScrollConnection(state, interaction))
                .anchoredDraggable(
                    state = state,
                    reverseDirection = false,
                    orientation = Orientation.Vertical,
                    flingBehavior = flingBehavior,
                ),
            reveal,
        )
        Spacer(
            modifier = Modifier
                // Drawn under the content, but measured after it so it reads the top the content just placed
                .zIndex(-1f)
                .fillMaxWidth()
                .offset { IntOffset(x = 0, y = sheetTop.floatValue.roundToInt()) }
                .layout { measurable, constraints ->
                    val height = (containerHeightPx - sheetTop.floatValue)
                        .roundToInt()
                        .coerceIn(0, constraints.maxHeight)
                    val placeable = measurable.measure(constraints.copy(minHeight = height, maxHeight = height))
                    layout(placeable.width, height) { placeable.place(0, 0) }
                }
                .shadow(elevation = Dimens.Small, shape = SheetShape)
                .background(color = MaterialTheme.colorScheme.surface, shape = SheetShape),
        )
    }
}

/**
 * Where the sheet is between its anchors, before the anchors are known it is the detent it heads to.
 */
private fun AnchoredDraggableState<RoutePlannerDetent>.revealFraction(): Float {
    val minimized = anchors.positionOf(RoutePlannerDetent.MINIMIZED)
    val expanded = anchors.positionOf(RoutePlannerDetent.EXPANDED)
    val current = offset
    val isPositioned = !current.isNaN() && !minimized.isNaN() && !expanded.isNaN()
    if (!isPositioned || minimized <= expanded) {
        return if (targetValue == RoutePlannerDetent.EXPANDED) 1f else 0f
    }
    return (minimized - current) / (minimized - expanded)
}

/**
 * Sits the content on the container's bottom, and measures both anchors from it while the sheet rests on one.
 */
private fun Modifier.sheetContentLayout(
    state: AnchoredDraggableState<RoutePlannerDetent>,
    reveal: RoutePlannerReveal,
    interaction: SheetInteraction,
    sheetTop: MutableFloatState,
    containerHeightPx: Float,
): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val fraction = reveal.fraction
        // The content height is linear in the fraction, so at rest it gives both anchors. A drag or a settle
        // keeps the anchors it started with: the content follows the offset on them either way.
        val isResting = fraction == 0f || fraction == 1f
        if (isResting && !interaction.isActive && !state.isAnimationRunning) {
            val minimizedHeight = placeable.height - fraction * reveal.expandedDeltaPx
            state.updateAnchorsIfChanged(
                minimized = containerHeightPx - minimizedHeight,
                expanded = containerHeightPx - minimizedHeight - reveal.expandedDeltaPx,
            )
        }
        sheetTop.floatValue = containerHeightPx - placeable.height
        layout(placeable.width, placeable.height) {
            placeable.place(x = 0, y = sheetTop.floatValue.roundToInt())
        }
    }

/**
 * Whether a finger or the settle after it lets go is moving the sheet.
 */
private class SheetInteraction {
    var isFingerDown by mutableStateOf(false)
    private var settleCount by mutableIntStateOf(0)

    val isActive: Boolean
        get() = isFingerDown || settleCount > 0

    suspend fun <T> settling(block: suspend () -> T): T {
        settleCount++
        try {
            return block()
        } finally {
            settleCount--
        }
    }
}

private fun AnchoredDraggableState<RoutePlannerDetent>.updateAnchorsIfChanged(minimized: Float, expanded: Float) {
    if (anchors.positionOf(RoutePlannerDetent.MINIMIZED) == minimized &&
        anchors.positionOf(RoutePlannerDetent.EXPANDED) == expanded
    ) {
        return
    }
    val newAnchors = DraggableAnchors {
        RoutePlannerDetent.MINIMIZED at minimized
        RoutePlannerDetent.EXPANDED at expanded
    }
    updateAnchors(newAnchors, targetValue)
}

@Composable
private fun rememberSheetNestedScrollConnection(
    state: AnchoredDraggableState<RoutePlannerDetent>,
    interaction: SheetInteraction,
): NestedScrollConnection {
    return remember(state, interaction) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                return if (delta < 0 && source == NestedScrollSource.UserInput) {
                    Offset(x = 0f, y = state.dispatchRawDelta(delta))
                } else {
                    Offset.Zero
                }
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
                if (source == NestedScrollSource.UserInput) {
                    Offset(x = 0f, y = state.dispatchRawDelta(available.y))
                } else {
                    Offset.Zero
                }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val isSheetDragged = !state.offset.isNaN() && state.offset > state.anchors.minPosition()
                if (available.y >= 0 || !isSheetDragged) {
                    return Velocity.Zero
                }
                interaction.settling { state.settle(AnchoredDraggableDefaults.SnapAnimationSpec) }
                return available
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                interaction.settling { state.settle(AnchoredDraggableDefaults.SnapAnimationSpec) }
                return available
            }
        }
    }
}
