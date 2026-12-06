package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quare.bibleplanner.feature.read.domain.model.ReaderSettingsModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadContentUiState
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.ReadUiState
import kotlin.math.roundToInt

private val bandExtraHeight = 14.dp
private val initialBandInset = 24.dp
private val handleTouchWidth = 44.dp
private val handleTouchHeight = 48.dp
private val handleHeight = 40.dp
private val handleGripWidth = 10.dp
private val handleGripHeight = 2.dp
private val barMargin = 16.dp
internal val rulerBarReserve = 72.dp

/*
 * Why: on a wide window the band belongs to Scripture, not to the screen. Only the text inside the state's lit range
 * dims, so the top bar, the chapter controls, the mini player and the pane beside the reader stay lit, and the band
 * runs from edge to edge of the reading pane. The handle sits at the pane's outer edge, away from the side pane and
 * from a hinge. The band's height and the way out are in ReadingRulerFloatingBar, which each screen draws over its
 * other overlays. The scrims take no taps, so a dimmed verse can still be selected.
 */
@Composable
internal fun ReadingRulerPaneOverlay(
    settings: ReaderSettingsModel,
    bandState: ReadingRulerBandState,
    isPaneNarrow: Boolean,
    reservesBarRoom: Boolean,
    modifier: Modifier = Modifier,
) {
    val scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = RULER_SCRIM_ALPHA)
    val density = LocalDensity.current
    val bandHeightPx = with(density) { toRulerBandHeight(settings).toPx() }
    val lineHeightPx = with(density) { toRulerLineHeight(settings).toPx() }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val heightPx = constraints.maxHeight.toFloat()
        val barReservePx = if (reservesBarRoom) with(density) { rulerBarReserve.toPx() } else 0f
        val initialInsetPx = with(density) { initialBandInset.toPx() }
        val clampTopPx = { topPx: Float ->
            val litTop = bandState.litTopPx()
            // Why: the band stops above its own bar, which would otherwise cover the lines it lights.
            val lastTop = (heightPx - bandState.litBottomPx() - barReservePx - bandHeightPx).coerceAtLeast(litTop)
            topPx.coerceIn(
                minimumValue = litTop,
                maximumValue = lastTop,
            )
        }
        val bandTopPx = { clampTopPx(bandState.offsetPx ?: (bandState.litTopPx() + initialInsetPx)) }
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val litTop = bandState.litTopPx()
                    val litEnd = size.height - bandState.litBottomPx()
                    val bandTop = bandTopPx()
                    val bandEnd = bandTop + bandHeightPx
                    drawRect(
                        color = scrimColor,
                        topLeft = Offset(
                            x = 0f,
                            y = litTop,
                        ),
                        size = Size(
                            width = size.width,
                            height = (bandTop - litTop).coerceAtLeast(0f),
                        ),
                    )
                    drawRect(
                        color = scrimColor,
                        topLeft = Offset(
                            x = 0f,
                            y = bandEnd,
                        ),
                        size = Size(
                            width = size.width,
                            height = (litEnd - bandEnd).coerceAtLeast(0f),
                        ),
                    )
                },
        )
        RulerPaneHandle(
            modifier = Modifier.offset {
                val handleTouchHeightPx = handleTouchHeight.toPx()
                IntOffset(
                    x = 0,
                    y = (bandTopPx() + (bandHeightPx - handleTouchHeightPx) / 2).roundToInt(),
                )
            },
            isPaneNarrow = isPaneNarrow,
            // Why: kept within the bounds, so a drag past an edge leaves no overshoot to come back later.
            onMove = { delta -> bandState.offsetPx = clampTopPx(bandTopPx() + delta) },
            lineHeightPx = lineHeightPx,
        )
    }
}

/*
 * Why: a wide reader has no bottom bar and its band has no room for controls, so they float at the bottom of the
 * reading pane, above whatever the lit range leaves to the bars. Drawn last by each screen, over the listening
 * overlay, and lifted by liftPx over a banner at the bottom, so its buttons are never covered. A narrow pane ends at
 * a hinge or at the side pane, so its bar keeps to the outer edge.
 */
@Composable
internal fun BoxScope.ReadingRulerFloatingBar(
    settings: ReaderSettingsModel,
    bandState: ReadingRulerBandState,
    isPaneNarrow: Boolean,
    liftPx: () -> Float,
    onEvent: (ReadUiEvent) -> Unit,
) {
    ReadingRulerBar(
        modifier = Modifier
            .align(if (isPaneNarrow) Alignment.BottomStart else Alignment.BottomEnd)
            .offset {
                IntOffset(
                    x = 0,
                    y = -(bandState.litBottomPx() + liftPx()).roundToInt(),
                )
            }.padding(barMargin),
        lines = settings.rulerLines,
        onEvent = onEvent,
    )
}

/*
 * Why: with a mouse the band follows the pointer over the text, so reading needs no dragging. It listens on the
 * way down to the text and consumes nothing, so hovering, scrolling and selecting a verse work as without the
 * ruler. A finger or a stylus keeps the handle: following a touch would move the band on every scroll. Over the room
 * kept for the ruler's bar the band stays where it was, so reaching for the bar doesn't lose the line being read.
 */
internal fun Modifier.readingRulerPointerFollow(
    settings: ReaderSettingsModel,
    bandState: ReadingRulerBandState,
    reservesBarRoom: Boolean,
): Modifier = pointerInput(
    keys = arrayOf(
        settings.fontSizeSp,
        settings.rulerLines,
        reservesBarRoom,
        bandState,
    ),
) {
    val bandHeightPx = toRulerBandHeight(settings).toPx()
    val barReservePx = if (reservesBarRoom) rulerBarReserve.toPx() else 0f
    awaitPointerEventScope {
        while (true) {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val pointer = event.changes.firstOrNull() ?: continue
            val isMouseMove = event.type == PointerEventType.Move && pointer.type == PointerType.Mouse
            val y = pointer.position.y
            val isOverText = y >= bandState.litTopPx() && y <= size.height - bandState.litBottomPx() - barReservePx
            if (isMouseMove && !pointer.pressed && isOverText) {
                bandState.offsetPx = y - bandHeightPx / 2
            }
        }
    }
}

@Composable
private fun RulerPaneHandle(
    isPaneNarrow: Boolean,
    lineHeightPx: Float,
    onMove: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.read_ruler_handle)
    val moveUp = stringResource(R.string.read_ruler_move_up)
    val moveDown = stringResource(R.string.read_ruler_move_down)
    Box(
        modifier = modifier
            .width(handleTouchWidth)
            .height(handleTouchHeight)
            .draggable(
                state = rememberDraggableState(onDelta = onMove),
                orientation = Orientation.Vertical,
            ).semantics {
                contentDescription = description
                customActions = listOf(
                    CustomAccessibilityAction(moveUp) {
                        onMove(-lineHeightPx)
                        true
                    },
                    CustomAccessibilityAction(moveDown) {
                        onMove(lineHeightPx)
                        true
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            modifier = Modifier
                .padding(start = if (isPaneNarrow) 2.dp else 8.dp)
                .width(if (isPaneNarrow) 20.dp else 24.dp)
                .height(handleHeight),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.inverseSurface,
            shadowElevation = 3.dp,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(
                    space = 4.dp,
                    alignment = Alignment.CenterVertically,
                ),
            ) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .width(handleGripWidth)
                            .height(handleGripHeight)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.inverseOnSurface),
                    )
                }
            }
        }
    }
}

// Why: the pane overlay draws over the text of a loaded chapter only; there is nothing to light while it loads.
internal val ReadUiState.isRulerOverText: Boolean
    get() = settings.isRulerEnabled && content is ReadContentUiState.Success

// Why: in sp, as the verses' own line height, so the band still covers whole lines at a larger system font size.
internal fun Density.toRulerLineHeight(settings: ReaderSettingsModel): Dp =
    (settings.fontSizeSp * VERSE_LINE_HEIGHT_RATIO).sp.toDp()

internal fun Density.toRulerBandHeight(settings: ReaderSettingsModel): Dp =
    toRulerLineHeight(settings) * settings.rulerLines + bandExtraHeight
