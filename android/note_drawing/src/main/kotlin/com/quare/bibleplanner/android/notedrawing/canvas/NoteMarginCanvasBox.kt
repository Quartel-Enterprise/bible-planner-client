package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max

private const val STROKE_BOTTOM_MARGIN = 4.0
private const val PEN_REPORT_INTERVAL_MILLIS = 250L
private val nextLineHeight = 24.dp
private val emptyCanvasHeight = 32.dp

/*
 * Why: a cell fills the height it is given, its verse's, until what is written needs more, and then keeps room for one more line. The
 * drawing itself ends where its ink does, so a verse shown shorter another time takes no more room than the note needs.
 */
@Composable
fun NoteMarginCanvasBox(
    state: NoteCanvasState,
    canvasGroup: NoteCanvasGroupState<*>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val drawing = state.noteDrawing
        val dpPerUnit = if (drawing == null) 1f else (maxWidth.value / drawing.canvasWidth).toFloat()
        // Why: a typed note as tall as its verse leaves nothing under it, and it can be written on too.
        val drawingHeight = drawing?.let { (it.canvasHeight * dpPerUnit).dp + nextLineHeight } ?: emptyCanvasHeight
        NoteCanvasSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(max(minHeight, drawingHeight))
                .reportPenUse(canvasGroup),
            state = state,
            canvasWidth = (maxWidth.value / dpPerUnit).toDouble(),
            isPenOnly = true,
            getCanvasHeight = { noteStroke ->
                noteStroke.strokePoints.maxOf { it.positionY } + noteStroke.lineWidth / 2 + STROKE_BOTTOM_MARGIN
            },
            pixelsPerUnit = dpPerUnit * LocalDensity.current.density,
        )
    }
}

/*
 * Why: a pen held over the margin counts too, so the bar is there before the first stroke. It moves a hundred times a
 * second, and each report starts the bar's wait again, so only some of the moves are told.
 */
private fun Modifier.reportPenUse(canvasGroup: NoteCanvasGroupState<*>): Modifier = pointerInput(canvasGroup) {
    awaitPointerEventScope {
        var lastReportMillis: Long? = null
        while (true) {
            val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.isPen() } ?: continue
            val isDue = lastReportMillis?.let { change.uptimeMillis - it >= PEN_REPORT_INTERVAL_MILLIS } ?: true
            if (isDue || change.pressed != change.previousPressed) {
                lastReportMillis = change.uptimeMillis
                canvasGroup.reportPenUse()
            }
        }
    }
}
