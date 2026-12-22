package com.quare.bibleplanner.android.notedrawing.canvas

import android.graphics.Matrix
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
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
        }
    }
}

// Why: a surface and a layer of its own, or each move of the pen would draw every finished stroke again.
@Composable
internal fun WetStrokeSurface(
    wetStroke: WetStroke,
    pixelsPerUnit: Float,
    modifier: Modifier = Modifier,
) {
    val renderer = remember { CanvasStrokeRenderer.create() }
    val strokeToView = remember(pixelsPerUnit) { Matrix().apply { setScale(pixelsPerUnit, pixelsPerUnit) } }
    Canvas(modifier = modifier.graphicsLayer()) {
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.withMatrix(strokeToView) {
                wetStroke.draw(
                    canvas = this,
                    renderer = renderer,
                    strokeToView = strokeToView,
                )
            }
        }
    }
}
