package hu.mostoha.mobile.kmp.huki.ui.features.offlineareadraw

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.min
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import hu.mostoha.mobile.huki.shared.SharedRes
import hu.mostoha.mobile.kmp.huki.features.map.MapUiState
import hu.mostoha.mobile.kmp.huki.features.offlineareadraw.OfflineAreaDrawUiEvents
import hu.mostoha.mobile.kmp.huki.features.offlineareadraw.OfflineAreaDrawUiState
import hu.mostoha.mobile.kmp.huki.features.offlineareadraw.OfflineAreaDrawViewModel
import hu.mostoha.mobile.kmp.huki.features.offlineareadraw.OfflineAreaEdge
import hu.mostoha.mobile.kmp.huki.features.offlineareadraw.OfflineAreaEdgeZoom
import hu.mostoha.mobile.kmp.huki.features.offlineareadraw.OfflineAreaFrame
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineDownloadStep
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineDownloadUiEffects
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineDownloadUiEvents
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineDownloadUiState
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineDownloadViewModel
import hu.mostoha.mobile.kmp.huki.features.offlinedownload.OfflineLayerOption
import hu.mostoha.mobile.kmp.huki.model.domain.BaseLayer
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineAreaBounds
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineDownloadSource
import hu.mostoha.mobile.kmp.huki.model.domain.OfflineLimits
import hu.mostoha.mobile.kmp.huki.model.domain.OverlayLayer
import hu.mostoha.mobile.kmp.huki.model.domain.Sheet
import hu.mostoha.mobile.kmp.huki.theme.Dimens
import hu.mostoha.mobile.kmp.huki.theme.HuKiTheme
import hu.mostoha.mobile.kmp.huki.theme.LocalIsDarkTheme
import hu.mostoha.mobile.kmp.huki.ui.features.offlinedownload.OfflineAreaSizePill
import hu.mostoha.mobile.kmp.huki.ui.features.offlinedownload.OfflineDownloadContent
import hu.mostoha.mobile.kmp.huki.util.TestTags
import hu.mostoha.mobile.kmp.huki.util.formatter.DistanceFormatter
import hu.mostoha.mobile.kmp.huki.util.mokoColor
import hu.mostoha.mobile.kmp.huki.util.mokoString
import hu.mostoha.mobile.kmp.huki.util.testTagAsResourceId
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel

private const val MASK_ALPHA = 0.3f
private const val MASK_DARK_ALPHA = 0.45f

@Composable
fun OfflineAreaDrawOverlay(
    sheet: Sheet.OfflineAreaDraw,
    mapUiState: MapUiState,
    onPanelHeightChange: (Dp?) -> Unit,
    onDownloadStarted: (OfflineAreaBounds) -> Unit,
    onLayoutChanged: () -> Unit,
    onClose: () -> Unit,
    onZoomOut: (Double) -> Unit,
    onManageAreasClick: () -> Unit,
    modifier: Modifier = Modifier,
    drawViewModel: OfflineAreaDrawViewModel = koinViewModel(),
    downloadViewModel: OfflineDownloadViewModel = koinViewModel(),
) {
    val drawState by drawViewModel.uiState.collectAsStateWithLifecycle()
    val downloadState by downloadViewModel.uiState.collectAsStateWithLifecycle()
    var isDownloadOpened by remember { mutableStateOf(false) }
    val currentOnPanelHeightChange by rememberUpdatedState(onPanelHeightChange)
    val close = {
        downloadViewModel.onEvent(OfflineDownloadUiEvents.AreaClosed)
        onClose()
    }
    DisposableEffect(drawViewModel) {
        drawViewModel.onEvent(OfflineAreaDrawUiEvents.Opened)
        onDispose {
            drawViewModel.onEvent(OfflineAreaDrawUiEvents.Dismissed)
            currentOnPanelHeightChange(null)
        }
    }
    LaunchedEffect(drawState.bounds) {
        val bounds = drawState.bounds ?: return@LaunchedEffect
        if (isDownloadOpened) {
            downloadViewModel.onEvent(OfflineDownloadUiEvents.AreaChanged(bounds))
        } else {
            downloadViewModel.onEvent(
                OfflineDownloadUiEvents.Opened(
                    source = OfflineDownloadSource.Manual(sheet.name, bounds),
                    baseLayer = mapUiState.baseLayer,
                    visibleOverlays = mapUiState.visibleOverlays,
                    isDrawn = true,
                ),
            )
            isDownloadOpened = true
        }
    }
    LaunchedEffect(downloadViewModel) {
        downloadViewModel.uiEffects.collect { effect ->
            when (effect) {
                OfflineDownloadUiEffects.Dismiss -> close()
                is OfflineDownloadUiEffects.Started -> {
                    (effect.source as? OfflineDownloadSource.Manual)?.let { onDownloadStarted(it.bounds) }
                }
            }
        }
    }
    BackHandler(onBack = close)
    // The area's layers show from the start, so the panel has its final height before the first estimate
    val pendingState = remember(mapUiState.baseLayer, mapUiState.visibleOverlays) {
        OfflineDownloadUiState.pendingArea(mapUiState.baseLayer, mapUiState.visibleOverlays)
    }
    val shownDownloadState = if (isDownloadOpened) downloadState else pendingState
    LaunchedEffect(shownDownloadState.maxAreaSquareKilometers) {
        drawViewModel.onEvent(OfflineAreaDrawUiEvents.MaxAreaChanged(shownDownloadState.maxAreaSquareKilometers))
    }
    OfflineAreaDrawContent(
        drawState = drawState,
        downloadState = shownDownloadState,
        isLocked = sheet.highlight != null ||
            (
                isDownloadOpened &&
                    (downloadState.step != OfflineDownloadStep.SELECT_LAYERS || downloadState.isStarting)
                ),
        onDrawEvent = drawViewModel::onEvent,
        onDownloadEvent = downloadViewModel::onEvent,
        onPanelHeightChange = onPanelHeightChange,
        onLayoutChanged = onLayoutChanged,
        onClose = close,
        onZoomOut = onZoomOut,
        onManageAreasClick = {
            downloadViewModel.onEvent(OfflineDownloadUiEvents.AreaClosed)
            onManageAreasClick()
        },
        modifier = modifier,
    )
}

@Composable
private fun OfflineAreaDrawContent(
    drawState: OfflineAreaDrawUiState,
    downloadState: OfflineDownloadUiState,
    isLocked: Boolean,
    onDrawEvent: (OfflineAreaDrawUiEvents) -> Unit,
    onDownloadEvent: (OfflineDownloadUiEvents) -> Unit,
    onPanelHeightChange: (Dp?) -> Unit,
    onLayoutChanged: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onZoomOut: (Double) -> Unit = {},
    onManageAreasClick: () -> Unit = {},
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val density = LocalDensity.current
    // Measured once per orientation: the camera is padded with it, a later change would move the frame off its center
    var panelHeight by remember { mutableStateOf<Dp?>(null) }
    var measuredLandscape by rememberSaveable { mutableStateOf<Boolean?>(null) }
    Box(modifier = modifier.fillMaxSize()) {
        panelHeight?.let { height ->
            AnimatedVisibility(visible = !isLocked, enter = fadeIn(), exit = fadeOut()) {
                AreaFrame(
                    uiState = drawState,
                    isLandscape = isLandscape,
                    panelHeight = height,
                    onFrameMeasured = { onDrawEvent(OfflineAreaDrawUiEvents.FrameMeasured(it.value.toDouble())) },
                    onFrameChange = { onDrawEvent(OfflineAreaDrawUiEvents.FrameChanged(it)) },
                    onZoomOut = onZoomOut,
                )
            }
        }
        Surface(
            shape = if (isLandscape) {
                RoundedCornerShape(Dimens.ExtraLarge)
            } else {
                RoundedCornerShape(topStart = Dimens.ExtraLarge, topEnd = Dimens.ExtraLarge)
            },
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = Dimens.Small,
            modifier = Modifier
                .then(
                    if (isLandscape) {
                        Modifier
                            .align(Alignment.BottomStart)
                            .navigationBarsPadding()
                            .padding(Dimens.Large)
                            .widthIn(max = Dimens.OfflineAreaDrawBarWidthLandscape)
                    } else {
                        Modifier
                            .align(Alignment.BottomCenter)
                            .widthIn(max = Dimens.OfflineAreaDrawBarMaxWidth)
                    },
                )
                .fillMaxWidth()
                .onSizeChanged { size ->
                    if (panelHeight == null && size.height > 0) {
                        val height = with(density) { size.height.toDp() }
                        panelHeight = height
                        onPanelHeightChange(height)
                        if (measuredLandscape != null && measuredLandscape != isLandscape) onLayoutChanged()
                        measuredLandscape = isLandscape
                    }
                },
        ) {
            OfflineDownloadContent(
                uiState = downloadState,
                onEvent = onDownloadEvent,
                onClose = onClose,
                onManageAreasClick = onManageAreasClick,
                areaLimitText = areaLimitText(drawState, downloadState.areaLimitingLayer),
                modifier = Modifier.padding(top = Dimens.Large),
            )
        }
    }
}

/**
 * The frame's edges are measured from the middle of the camera's padded region, which is the camera's center.
 */
@Composable
private fun AreaFrame(
    uiState: OfflineAreaDrawUiState,
    isLandscape: Boolean,
    panelHeight: Dp,
    onFrameMeasured: (Dp) -> Unit,
    onFrameChange: (OfflineAreaFrame) -> Unit,
    onZoomOut: (Double) -> Unit,
) {
    val layoutDirection = LocalLayoutDirection.current
    val framePadding = Dimens.offlineAreaDrawFramePadding(isLandscape, panelHeight)
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val left = framePadding.calculateLeftPadding(layoutDirection)
        val top = framePadding.calculateTopPadding()
        val regionWidth = maxWidth - left - framePadding.calculateRightPadding(layoutDirection)
        val regionHeight = maxHeight - top - framePadding.calculateBottomPadding()
        val maxSide = min(regionWidth, regionHeight)
        LaunchedEffect(maxSide) { onFrameMeasured(maxSide) }
        val frame = uiState.frame
        val center = DpOffset(left + regionWidth / 2, top + regionHeight / 2)
        val frameLeft = center.x - maxSide * frame.left
        val frameTop = center.y - maxSide * frame.top
        val frameRight = center.x + maxSide * frame.right
        val frameBottom = center.y + maxSide * frame.bottom
        val maskColor = Color.Black.copy(alpha = if (LocalIsDarkTheme.current) MASK_DARK_ALPHA else MASK_ALPHA)
        val handleColor = mokoColor(SharedRes.colors.primary)
        Canvas(modifier = Modifier.fillMaxSize().testTagAsResourceId(TestTags.OFFLINE_AREA_DRAW_FRAME)) {
            val rect = Rect(frameLeft.toPx(), frameTop.toPx(), frameRight.toPx(), frameBottom.toPx())
            drawAreaFrame(rect, maskColor, handleColor)
        }
        Box(
            modifier = Modifier
                .offset(x = frameLeft, y = frameTop)
                .size(width = frameRight - frameLeft, height = frameBottom - frameTop)
                .areaSizeSemantics(
                    label = mokoString(SharedRes.strings.offline_area_draw_a11y_handle),
                    increaseLabel = mokoString(SharedRes.strings.offline_area_draw_a11y_increase),
                    decreaseLabel = mokoString(SharedRes.strings.offline_area_draw_a11y_decrease),
                    frame = frame,
                    onFrameChange = onFrameChange,
                ),
        ) {
            uiState.areaSquareKilometers?.let { area ->
                OfflineAreaSizePill(
                    areaSquareKilometers = area,
                    isError = uiState.isTooLarge || uiState.isTooSmall,
                    testTag = TestTags.OFFLINE_AREA_DRAW_SIZE,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .belowFrame(),
                )
            }
        }
        val density = LocalDensity.current
        val centerPx = with(density) { Offset(center.x.toPx(), center.y.toPx()) }
        val maxSidePx = with(density) { maxSide.toPx() }
        val currentFrame by rememberUpdatedState(frame)
        var dragStartFrame by remember { mutableStateOf(frame) }
        var isPastLimit by remember { mutableStateOf(false) }
        EdgeZoomEffect(isPastLimit, uiState.areaSquareKilometers, uiState.maxAreaSquareKilometers, onZoomOut)
        listOf(-1 to -1, 1 to -1, -1 to 1, 1 to 1).forEach { (signX, signY) ->
            val reach = { point: Offset -> (point.x - centerPx.x) * signX + (point.y - centerPx.y) * signY }
            FrameHandle(
                position = DpOffset(if (signX < 0) frameLeft else frameRight, if (signY < 0) frameTop else frameBottom),
                testTag = TestTags.OFFLINE_AREA_DRAW_HANDLE,
                onDragStart = { dragStartFrame = currentFrame },
                onDrag = { start, position ->
                    val startReach = reach(start)
                    if (startReach > 0f) {
                        val factor = reach(position) / startReach
                        isPastLimit = dragStartFrame.isScaledPastLimit(factor)
                        onFrameChange(dragStartFrame.scaled(factor))
                    }
                },
                onDragEnd = { isPastLimit = false },
            )
        }
        OfflineAreaEdge.entries.forEach { edge ->
            FrameHandle(
                position = edge.handlePosition(frameLeft, frameTop, frameRight, frameBottom),
                testTag = TestTags.OFFLINE_AREA_DRAW_EDGE_HANDLE,
                onDragStart = {},
                onDrag = { _, position ->
                    val distance = edge.distance(centerPx, position) / maxSidePx
                    isPastLimit = OfflineAreaFrame.isEdgePastLimit(distance)
                    onFrameChange(currentFrame.withEdge(edge, distance))
                },
                onDragEnd = { isPastLimit = false },
            )
        }
    }
}

/**
 * Zooms the map out while a handle is held past the frame's limit, after a short hold.
 */
@Composable
private fun EdgeZoomEffect(
    isPastLimit: Boolean,
    areaSquareKilometers: Double?,
    maxAreaSquareKilometers: Double,
    onZoomOut: (Double) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val currentArea by rememberUpdatedState(areaSquareKilometers)
    val currentMaxArea by rememberUpdatedState(maxAreaSquareKilometers)
    val currentOnZoomOut by rememberUpdatedState(onZoomOut)
    LaunchedEffect(isPastLimit) {
        if (!isPastLimit) return@LaunchedEffect
        delay(OfflineAreaEdgeZoom.HOLD_DELAY_MILLIS)
        haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val step = OfflineAreaEdgeZoom.zoomOutStep((now - last) / NANOS_PER_SECOND, currentArea, currentMaxArea)
            last = now
            if (step > 0.0) currentOnZoomOut(step)
        }
    }
}

private const val NANOS_PER_SECOND = 1_000_000_000.0

private fun OfflineAreaEdge.handlePosition(
    left: Dp,
    top: Dp,
    right: Dp,
    bottom: Dp,
): DpOffset =
    when (this) {
        OfflineAreaEdge.LEFT -> DpOffset(left, (top + bottom) / 2)
        OfflineAreaEdge.TOP -> DpOffset((left + right) / 2, top)
        OfflineAreaEdge.RIGHT -> DpOffset(right, (top + bottom) / 2)
        OfflineAreaEdge.BOTTOM -> DpOffset((left + right) / 2, bottom)
    }

private fun OfflineAreaEdge.distance(center: Offset, position: Offset): Float =
    when (this) {
        OfflineAreaEdge.LEFT -> center.x - position.x
        OfflineAreaEdge.TOP -> center.y - position.y
        OfflineAreaEdge.RIGHT -> position.x - center.x
        OfflineAreaEdge.BOTTOM -> position.y - center.y
    }

/**
 * A corner scales the frame by how far it moved along its diagonal, an edge moves only itself.
 */
@Composable
private fun FrameHandle(
    position: DpOffset,
    testTag: String,
    onDragStart: () -> Unit,
    onDrag: (start: Offset, position: Offset) -> Unit,
    onDragEnd: () -> Unit,
) {
    val density = LocalDensity.current
    val currentPosition by rememberUpdatedState(position)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val touchSize = Dimens.OfflineAreaDrawHandleTouchSize
    Box(
        modifier = Modifier
            .offset(x = position.x - touchSize / 2, y = position.y - touchSize / 2)
            .size(touchSize)
            .testTag(testTag)
            .pointerInput(Unit) {
                var start = Offset.Zero
                var pointer = Offset.Zero
                detectDragGestures(
                    onDragStart = {
                        start = with(density) { Offset(currentPosition.x.toPx(), currentPosition.y.toPx()) }
                        pointer = start
                        currentOnDragStart()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        pointer += dragAmount
                        currentOnDrag(start, pointer)
                    },
                    onDragEnd = { currentOnDragEnd() },
                    onDragCancel = { currentOnDragEnd() },
                )
            },
    )
}

private fun Modifier.areaSizeSemantics(
    label: String,
    increaseLabel: String,
    decreaseLabel: String,
    frame: OfflineAreaFrame,
    onFrameChange: (OfflineAreaFrame) -> Unit,
): Modifier =
    semantics {
        contentDescription = label
        customActions = listOf(
            CustomAccessibilityAction(increaseLabel) {
                onFrameChange(frame.scaled(OfflineAreaFrame.ACCESSIBILITY_SCALE_STEP))
                true
            },
            CustomAccessibilityAction(decreaseLabel) {
                onFrameChange(frame.scaled(1 / OfflineAreaFrame.ACCESSIBILITY_SCALE_STEP))
                true
            },
        )
    }

private fun DrawScope.drawAreaFrame(frame: Rect, maskColor: Color, handleColor: Color) {
    clipRect(frame.left, frame.top, frame.right, frame.bottom, clipOp = ClipOp.Difference) {
        drawRect(maskColor)
    }
    drawRect(
        color = Color.White,
        topLeft = frame.topLeft,
        size = frame.size,
        style = Stroke(Dimens.OfflineAreaDrawFrameBorder.toPx()),
    )
    val handleStroke = Dimens.OfflineAreaDrawHandleStroke.toPx()
    val handleRadius = Dimens.OfflineAreaDrawHandleRadius.toPx()
    listOf(frame.topLeft, frame.topRight, frame.bottomLeft, frame.bottomRight).forEach { corner ->
        drawCircle(color = Color.White, radius = handleRadius, center = corner)
        drawCircle(handleColor, radius = handleRadius - handleStroke / 2, center = corner, style = Stroke(handleStroke))
    }
    val long = Dimens.OfflineAreaDrawEdgeHandleLength.toPx()
    val short = Dimens.OfflineAreaDrawEdgeHandleThickness.toPx()
    listOf(
        frame.centerLeft to Size(short, long),
        frame.centerRight to Size(short, long),
        frame.topCenter to Size(long, short),
        frame.bottomCenter to Size(long, short),
    ).forEach { (center, size) ->
        val topLeft = center - Offset(size.width / 2, size.height / 2)
        val radius = CornerRadius(short / 2)
        drawRoundRect(Color.White, topLeft, size, radius)
        drawRoundRect(
            color = handleColor,
            topLeft = topLeft + Offset(handleStroke / 2, handleStroke / 2),
            size = Size(size.width - handleStroke, size.height - handleStroke),
            cornerRadius = CornerRadius(short / 2 - handleStroke / 2),
            style = Stroke(handleStroke),
        )
    }
}

/**
 * Lays the content just below the frame's bottom edge, as wide as it needs.
 */
private fun Modifier.belowFrame(): Modifier =
    layout { measurable, _ ->
        val placeable = measurable.measure(Constraints())
        val gap = Dimens.Large.roundToPx()
        layout(placeable.width, placeable.height) {
            placeable.place(0, placeable.height + gap)
        }
    }

@Composable
private fun areaLimitText(uiState: OfflineAreaDrawUiState, limitingLayer: OfflineLayerOption?): String? =
    when {
        uiState.isTooLarge && limitingLayer != null -> mokoString(
            SharedRes.strings.offline_area_draw_too_large_for_layer,
            mokoString(limitingLayer.title),
            DistanceFormatter.formatArea(uiState.maxAreaSquareKilometers),
        )
        uiState.isTooLarge -> mokoString(
            SharedRes.strings.offline_area_draw_too_large,
            DistanceFormatter.formatArea(uiState.maxAreaSquareKilometers),
        )
        uiState.isTooSmall -> mokoString(
            SharedRes.strings.offline_area_draw_too_small,
            DistanceFormatter.formatArea(OfflineLimits.MIN_AREA_SQUARE_KILOMETERS),
        )
        else -> null
    }

@Preview(heightDp = 840)
@Composable
private fun OfflineAreaDrawContentPreview() {
    HuKiTheme {
        OfflineAreaDrawContent(
            drawState = OfflineAreaDrawUiState(areaSquareKilometers = 48.6),
            downloadState = OfflineDownloadUiState.pendingArea(
                BaseLayer.OUTDOORS,
                listOf(OverlayLayer.TURISTAUTAK),
            ),
            isLocked = false,
            onDrawEvent = {},
            onDownloadEvent = {},
            onPanelHeightChange = {},
            onLayoutChanged = {},
            onClose = {},
        )
    }
}

@Preview(heightDp = 840)
@Composable
private fun OfflineAreaDrawContentTooLargePreview() {
    HuKiTheme {
        OfflineAreaDrawContent(
            drawState = OfflineAreaDrawUiState(
                areaSquareKilometers = 600.0,
                maxAreaSquareKilometers = OfflineLimits.MAX_RASTER_AREA_SQUARE_KILOMETERS,
            ),
            downloadState = OfflineDownloadUiState.pendingArea(
                BaseLayer.OUTDOORS,
                listOf(OverlayLayer.FREEMAP_HIKING),
            ),
            isLocked = false,
            onDrawEvent = {},
            onDownloadEvent = {},
            onPanelHeightChange = {},
            onLayoutChanged = {},
            onClose = {},
        )
    }
}
