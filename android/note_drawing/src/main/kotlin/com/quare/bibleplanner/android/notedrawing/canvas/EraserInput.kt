package com.quare.bibleplanner.android.notedrawing.canvas

import android.view.MotionEvent
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEvent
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
                    if (eraser == null) {
                        if (event.isLiftCancelled()) state.cancelErase() else state.finishErase()
                    }
                }
            } while (event.changes.any { it.pressed })
        } finally {
            // Why: a pass that ended is already settled; one still open was taken away, often a palm the screen rejected.
            state.cancelErase()
        }
    }
}

/*
 * Why: from Android 13 on, a palm the screen rejects while another pointer is down is lifted like any other, and only
 * this flag tells. The constant is inlined, and older versions never set it.
 */
internal fun PointerEvent.isLiftCancelled(): Boolean =
    motionEvent?.let { it.flags and MotionEvent.FLAG_CANCELED != 0 } ?: false

internal fun PointerInputChange.isEraserEnd(): Boolean = type == PointerType.Eraser

// Why: a pen's either end counts, since the hand that holds it rests on the screen whichever one it writes with.
internal fun PointerInputChange.canTakeOverFrom(currentChange: PointerInputChange?): Boolean =
    currentChange == null || (isPen() && !currentChange.isPen())

// Why: either end of a stylus, the tip that writes and the one that erases.
fun PointerInputChange.isPen(): Boolean = type == PointerType.Stylus || type == PointerType.Eraser

private fun NoteCanvasState.eraseAlong(
    start: Offset,
    end: Offset,
    padding: Float,
    inkStrokes: InkStrokeCache,
) {
    val path = MutableParallelogram().populateFromSegmentAndPadding(
        segment = MutableSegment(
            start = start.toInkVec(),
            end = end.toInkVec(),
        ),
        padding = padding,
    )
    eraseStrokes { noteStroke -> inkStrokes.getOrNull(noteStroke)?.isTouchedBy(path) == true }
}

private fun Offset.toInkVec(): MutableVec = MutableVec(
    x = x,
    y = y,
)

private fun Stroke.isTouchedBy(path: MutableParallelogram): Boolean = shape.intersects(
    parallelogram = path,
    meshToParallelogram = AffineTransform.IDENTITY,
)
