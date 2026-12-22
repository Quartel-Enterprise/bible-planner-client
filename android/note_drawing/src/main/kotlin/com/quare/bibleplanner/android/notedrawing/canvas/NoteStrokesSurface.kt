package com.quare.bibleplanner.android.notedrawing.canvas

import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.core.graphics.withMatrix
import androidx.ink.rendering.android.canvas.CanvasStrokeRenderer
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke

// Why: origin is the canvas point, in the drawing's own units, that lands on the view's top left corner.
@Composable
internal fun NoteStrokesSurface(
    noteStrokes: List<NoteStroke>,
    inkStrokes: InkStrokeCache,
    pixelsPerUnit: Float,
    modifier: Modifier = Modifier,
    origin: Offset = Offset.Zero,
    wetStroke: WetStroke? = null,
) {
    val renderer = remember { CanvasStrokeRenderer.create() }
    val strokeToView = remember(pixelsPerUnit, origin) {
        Matrix().apply {
            setTranslate(-origin.x, -origin.y)
            postScale(pixelsPerUnit, pixelsPerUnit)
        }
    }
    Canvas(modifier = modifier) {
        drawIntoCanvas { canvas ->
            noteStrokes.forEach { noteStroke ->
                inkStrokes.getOrNull(noteStroke)?.let { inkStroke ->
                    canvas.nativeCanvas.withMatrix(strokeToView) {
                        renderer.draw(
                            canvas = this,
                            stroke = inkStroke,
                            strokeToScreenTransform = strokeToView,
                        )
                    }
                }
            }
            wetStroke?.let { safeWetStroke ->
                canvas.nativeCanvas.withMatrix(strokeToView) {
                    safeWetStroke.draw(
                        canvas = this,
                        renderer = renderer,
                        strokeToView = strokeToView,
                    )
                }
            }
        }
    }
}
