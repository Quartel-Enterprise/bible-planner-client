package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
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
 * selected.
 */
internal fun Modifier.eraserInput(
    state: NoteCanvasState,
    inkStrokes: InkStrokeCache,
    pixelsPerUnit: Float,
    isErasing: (PointerInputChange) -> Boolean,
): Modifier = pointerInput(state to inkStrokes, pixelsPerUnit) {
    awaitEachGesture {
        val down = awaitFirstDown(
            requireUnconsumed = false,
            pass = PointerEventPass.Initial,
        )
        if (!isErasing(down)) return@awaitEachGesture
        val padding = ERASER_PADDING_DP * density / pixelsPerUnit
        state.startErase()
        try {
            down.consume()
            var previousPosition = down.position
            var isPressed = true
            state.eraseAlong(
                start = previousPosition / pixelsPerUnit,
                end = previousPosition / pixelsPerUnit,
                padding = padding,
                inkStrokes = inkStrokes,
            )
            while (isPressed) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach(PointerInputChange::consume)
                val change = event.changes.find { it.id == down.id }
                isPressed = change?.pressed == true
                change?.let { safeChange ->
                    state.eraseAlong(
                        start = previousPosition / pixelsPerUnit,
                        end = safeChange.position / pixelsPerUnit,
                        padding = padding,
                        inkStrokes = inkStrokes,
                    )
                    previousPosition = safeChange.position
                }
            }
        } finally {
            state.finishErase()
        }
    }
}

internal fun PointerInputChange.isEraserEnd(): Boolean = type == PointerType.Eraser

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
