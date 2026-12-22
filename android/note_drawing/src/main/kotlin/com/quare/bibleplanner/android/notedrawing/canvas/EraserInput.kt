package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.ink.geometry.AffineTransform
import androidx.ink.geometry.Intersection.intersects
import androidx.ink.geometry.MutableParallelogram
import androidx.ink.geometry.MutableSegment
import androidx.ink.geometry.MutableVec
import androidx.ink.strokes.Stroke

private const val ERASER_PADDING_DP = 8f

/*
 * Why: it sees the pointers before the ink below does and consumes the ones that erase, so the same gesture never also
 * draws, and neither the sheet nor its scroll moves under it. The other end of a stylus always erases, whichever tool is
 * selected. A pen takes over from a finger, the side of the hand that holds it, and what the hand erased comes back.
 */
internal fun Modifier.eraserInput(
    state: NoteCanvasState,
    inkStrokes: InkStrokeCache,
    pixelsPerUnit: Float,
    isErasing: (PointerInputChange) -> Boolean,
): Modifier = pointerInput(state to inkStrokes, pixelsPerUnit) {
    awaitEachGesture {
        val padding = ERASER_PADDING_DP * density / pixelsPerUnit
        var eraser: PointerInputChange? = null
        try {
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val newEraser = event.changes.find { change ->
                    change.changedToDownIgnoreConsumed() && change.canTakeOverFrom(eraser) && isErasing(change)
                }
                if (newEraser != null) {
                    state.cancelErase()
                    state.startErase()
                    eraser = newEraser
                }
                eraser?.let { previousChange ->
                    val change = event.changes.find { it.id == previousChange.id }
                    change?.let { safeChange ->
                        state.eraseAlong(
                            start = previousChange.position / pixelsPerUnit,
                            end = safeChange.position / pixelsPerUnit,
                            padding = padding,
                            inkStrokes = inkStrokes,
                        )
                    }
                    event.changes.forEach(PointerInputChange::consume)
                    eraser = change?.takeIf { it.pressed }
                    if (eraser == null) state.finishErase()
                }
            } while (event.changes.any { it.pressed })
        } finally {
            state.finishErase()
        }
    }
}

internal fun PointerInputChange.isEraserEnd(): Boolean = type == PointerType.Eraser

// Why: a pen's either end counts, since the hand that holds it rests on the screen whichever one it writes with.
internal fun PointerInputChange.canTakeOverFrom(currentChange: PointerInputChange?): Boolean =
    currentChange == null || (isPen() && !currentChange.isPen())

private fun PointerInputChange.isPen(): Boolean = type == PointerType.Stylus || type == PointerType.Eraser

private fun NoteCanvasState.eraseAlong(
    start: Offset,
    end: Offset,
    padding: Float,
    inkStrokes: InkStrokeCache,
) {
    val path = MutableParallelogram().populateFromSegmentAndPadding(
        segment = MutableSegment(
            start = MutableVec(start.x, start.y),
            end = MutableVec(end.x, end.y),
        ),
        padding = padding,
    )
    eraseStrokes { noteStroke -> inkStrokes.getOrNull(noteStroke)?.isTouchedBy(path) == true }
}

private fun Stroke.isTouchedBy(path: MutableParallelogram): Boolean = shape.intersects(
    parallelogram = path,
    meshToParallelogram = AffineTransform.IDENTITY,
)
