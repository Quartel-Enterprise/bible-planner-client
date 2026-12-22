package com.quare.bibleplanner.android.notedrawing.canvas

import android.graphics.Canvas
import android.graphics.Matrix
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.ink.brush.Brush
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import androidx.ink.strokes.ImmutableStrokeInputBatch
import androidx.ink.strokes.InProgressStroke
import androidx.ink.strokes.MutableStrokeInputBatch
import androidx.ink.strokes.Stroke
import androidx.ink.strokes.StrokeInput
import com.quare.bibleplanner.android.notedrawing.mapper.dropInvalidAfter

/*
 * Why: the stroke under the finger is drawn here, with the rest of the canvas, and not by the InProgressStrokes of
 * androidx.ink. That one draws on a thread of its own and, in 1.0.0, frees its renderer while the thread still uses it
 * when the canvas leaves the screen, which closes the app when a note is saved right after its last stroke.
 */
@Stable
internal class WetStroke {
    private val inProgressStroke = InProgressStroke()
    private var lastInput: StrokeInput? = null
    private var revision by mutableIntStateOf(0)

    var isDrawing: Boolean = false
        private set

    fun start(brush: Brush) {
        inProgressStroke.start(brush)
        lastInput = null
        isDrawing = true
        revision++
    }

    fun extend(strokeInputs: List<StrokeInput>) {
        val validInputs = strokeInputs.dropInvalidAfter(lastInput)
        if (validInputs.isEmpty()) return
        lastInput = validInputs.last()
        inProgressStroke.enqueueInputs(
            realInputs = MutableStrokeInputBatch().add(validInputs),
            predictedInputs = ImmutableStrokeInputBatch.EMPTY,
        )
        inProgressStroke.updateShape()
        revision++
    }

    fun buildFinishedStroke(): Stroke {
        inProgressStroke.finishInput()
        inProgressStroke.updateShape()
        cancel()
        return inProgressStroke.toImmutable()
    }

    fun cancel() {
        isDrawing = false
        revision++
    }

    fun draw(
        canvas: Canvas,
        renderer: CanvasStrokeRenderer,
        strokeToView: Matrix,
    ) {
        // Why: the ink's own stroke isn't observable, so reading the revision is what redraws the canvas as it grows.
        revision
        if (!isDrawing) return
        renderer.draw(
            canvas = canvas,
            inProgressStroke = inProgressStroke,
            strokeToScreenTransform = strokeToView,
        )
    }
}
