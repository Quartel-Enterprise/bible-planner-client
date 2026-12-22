package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.toSize
import androidx.ink.brush.Brush
import androidx.ink.strokes.Stroke
import androidx.ink.strokes.StrokeInput
import com.quare.bibleplanner.android.notedrawing.mapper.toStrokeInputs

/*
 * Why: one pointer draws at a time, and a pen takes over from a finger, since the finger that got there first is the
 * side of the hand that holds it. Every pointer on the screen is consumed, so the sheet stays still under the writing; the
 * wheel of a mouse is not, and still scrolls it. With isPenOnly a finger draws nothing and is only consumed while a pen
 * writes.
 */
internal fun Modifier.drawingInput(
    wetStroke: WetStroke,
    pixelsPerUnit: Float,
    isPenOnly: Boolean,
    nextBrush: () -> Brush?,
    onStrokeFinish: (Stroke) -> Unit,
): Modifier = pointerInput(
    keys = arrayOf(
        wetStroke,
        pixelsPerUnit,
        isPenOnly,
    ),
) {
    awaitEachGesture {
        try {
            drawStrokes(
                wetStroke = wetStroke,
                pixelsPerUnit = pixelsPerUnit,
                isPenOnly = isPenOnly,
                nextBrush = nextBrush,
                onStrokeFinish = onStrokeFinish,
            )
        } finally {
            if (wetStroke.isDrawing) wetStroke.cancel()
        }
    }
}

private suspend fun AwaitPointerEventScope.drawStrokes(
    wetStroke: WetStroke,
    pixelsPerUnit: Float,
    isPenOnly: Boolean,
    nextBrush: () -> Brush?,
    onStrokeFinish: (Stroke) -> Unit,
) {
    var drawingPointer: DrawingPointer? = null
    do {
        val event = awaitPointerEvent()
        val newPointer = event.findNewPointer(drawingPointer)?.takeIf { it.isPen || !isPenOnly }
        val brush = newPointer?.let { nextBrush() }
        if (brush != null) {
            drawingPointer = newPointer
            wetStroke.start(brush)
        }
        val shouldConsume = drawingPointer != null || !isPenOnly
        drawingPointer?.let { pointer ->
            val change = event.changes.find { it.id == pointer.composeId }?.takeUnless(PointerInputChange::isConsumed)
            val strokeInputs = change?.let { safeChange ->
                event.findStrokeInputs(
                    pointer = pointer,
                    change = safeChange,
                    pixelsPerUnit = pixelsPerUnit,
                    // Why: a margin's canvas grows down to hold what is written past its end, so only its sides are edges.
                    canvasSize = size.toSize().let { if (isPenOnly) it.copy(height = Float.MAX_VALUE) else it },
                )
            }
            if (strokeInputs == null || (!change.pressed && event.isLiftCancelled())) {
                wetStroke.cancel()
            } else {
                wetStroke.extend(strokeInputs)
                if (!change.pressed) onStrokeFinish(wetStroke.buildFinishedStroke())
            }
            if (!wetStroke.isDrawing) drawingPointer = null
        }
        if (shouldConsume) {
            event.changes.filter { it.pressed || it.previousPressed }.forEach(PointerInputChange::consume)
        }
    } while (event.changes.any { it.pressed })
}

private fun PointerEvent.findNewPointer(drawingPointer: DrawingPointer?): DrawingPointer? {
    val motionEvent = motionEvent ?: return null
    val downChange = changes.find { change ->
        change.changedToDown() && (drawingPointer == null || (change.isPen() && !drawingPointer.isPen))
    } ?: return null
    return DrawingPointer(
        composeId = downChange.id,
        // Why: Compose gives pointers ids of its own; the one going down is always the event's action.
        motionEventId = motionEvent.getPointerId(motionEvent.actionIndex),
        startMillis = downChange.uptimeMillis,
        isPen = downChange.isPen(),
    )
}

private fun PointerEvent.findStrokeInputs(
    pointer: DrawingPointer,
    change: PointerInputChange,
    pixelsPerUnit: Float,
    canvasSize: Size,
): List<StrokeInput>? {
    val motionEvent = motionEvent ?: return null
    val pointerIndex = motionEvent.findPointerIndex(pointer.motionEventId).takeIf { it >= 0 } ?: return null
    return change.toStrokeInputs(
        motionEvent = motionEvent,
        pointerIndex = pointerIndex,
        strokeStartMillis = pointer.startMillis,
        pixelsPerUnit = pixelsPerUnit,
        canvasSize = canvasSize,
    )
}

private class DrawingPointer(
    val composeId: PointerId,
    val motionEventId: Int,
    val startMillis: Long,
    val isPen: Boolean,
)
