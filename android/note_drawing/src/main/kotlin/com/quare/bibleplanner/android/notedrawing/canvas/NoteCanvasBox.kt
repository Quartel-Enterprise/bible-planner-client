package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.ink.authoring.compose.InProgressStrokes
import androidx.ink.brush.Brush
import androidx.ink.strokes.Stroke
import com.quare.bibleplanner.android.notedrawing.R
import com.quare.bibleplanner.android.notedrawing.mapper.createInkBrush
import com.quare.bibleplanner.android.notedrawing.mapper.toNoteStroke
import com.quare.bibleplanner.android.notedrawing.model.NoteCanvasTool
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeTool
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor

private const val PEN_WIDTH = 2.5
private const val MARKER_WIDTH = 14.0
private val markerColor = HighlightColor.Preset(PresetHighlightColor.YELLOW)
private val canvasShape = RoundedCornerShape(16.dp)

/*
 * Why: a drawing scales by its width, so its height follows from the view's; a canvas shorter than minHeight is given
 * the rest of the room below what is written.
 */
@Composable
fun NoteCanvasBox(
    state: NoteCanvasState,
    minHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val canvasDescription = stringResource(R.string.note_canvas_description)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .clip(canvasShape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            // Why: a word that starts at the edge of the screen must not go back and lose what is written.
            .systemGestureExclusion()
            .semantics { contentDescription = canvasDescription },
        contentAlignment = Alignment.Center,
    ) {
        val drawing = state.noteDrawing
        val dpPerUnit = if (drawing == null) 1f else (maxWidth.value / drawing.canvasWidth).toFloat()
        val height = max(minHeight, ((drawing?.canvasHeight ?: 0.0) * dpPerUnit).dp)
        NoteCanvasSurface(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
            state = state,
            canvasWidth = (maxWidth.value / dpPerUnit).toDouble(),
            canvasHeight = (height.value / dpPerUnit).toDouble(),
            pixelsPerUnit = dpPerUnit * LocalDensity.current.density,
        )
        if (drawing == null) {
            Text(
                modifier = Modifier.padding(horizontal = 24.dp),
                text = stringResource(R.string.note_canvas_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun NoteCanvasSurface(
    state: NoteCanvasState,
    canvasWidth: Double,
    canvasHeight: Double,
    pixelsPerUnit: Float,
    modifier: Modifier,
) {
    val themeInkColor = MaterialTheme.colorScheme.onSurface
    val inkStrokes = rememberInkStrokeCache(
        noteDrawing = state.noteDrawing,
        themeInkColor = themeInkColor,
    )
    val penBrush = remember(themeInkColor) {
        createInkBrush(
            strokeTool = NoteStrokeTool.PEN,
            inkColor = null,
            lineWidth = PEN_WIDTH,
            themeInkColor = themeInkColor,
        )
    }
    val markerBrush = remember(themeInkColor) {
        createInkBrush(
            strokeTool = NoteStrokeTool.MARKER,
            inkColor = markerColor,
            lineWidth = MARKER_WIDTH,
            themeInkColor = themeInkColor,
        )
    }
    val selectedBrush by rememberUpdatedState(
        when (state.selectedTool) {
            NoteCanvasTool.PEN -> penBrush
            NoteCanvasTool.MARKER -> markerBrush
            NoteCanvasTool.ERASER -> null
        },
    )
    Box(
        modifier = modifier.eraserInput(
            state = state,
            inkStrokes = inkStrokes,
            pixelsPerUnit = pixelsPerUnit,
            isErasing = { change -> state.selectedTool == NoteCanvasTool.ERASER || change.isEraserEnd() },
        ),
    ) {
        NoteStrokesSurface(
            modifier = Modifier.fillMaxSize(),
            noteStrokes = state.noteDrawing?.strokes.orEmpty(),
            inkStrokes = inkStrokes,
            pixelsPerUnit = pixelsPerUnit,
        )
        StrokeAuthoringOverlay(
            defaultBrush = penBrush,
            nextBrush = { selectedBrush },
            pixelsPerUnit = pixelsPerUnit,
            onStrokesFinished = { finishedStrokes ->
                val noteStrokes = finishedStrokes.map { inkStroke ->
                    val isMarker = inkStroke.brush.family == markerBrush.family
                    val noteStroke = inkStroke.toNoteStroke(
                        strokeTool = if (isMarker) NoteStrokeTool.MARKER else NoteStrokeTool.PEN,
                        inkColor = markerColor.takeIf { isMarker },
                    )
                    inkStrokes.put(
                        noteStroke = noteStroke,
                        inkStroke = inkStroke,
                    )
                    noteStroke
                }
                state.addStrokes(
                    noteStrokes = noteStrokes,
                    canvasWidth = canvasWidth,
                    canvasHeight = canvasHeight,
                )
            },
        )
    }
}

/*
 * Why: the ink listens to pointers under the matrix it is given, so a new one on every recomposition would cancel the
 * stroke being drawn; it changes only with the scale.
 */
@Composable
private fun StrokeAuthoringOverlay(
    defaultBrush: Brush,
    nextBrush: () -> Brush?,
    pixelsPerUnit: Float,
    onStrokesFinished: (List<Stroke>) -> Unit,
) {
    val pointerToCanvas = remember(pixelsPerUnit) {
        Matrix().apply {
            scale(
                x = 1 / pixelsPerUnit,
                y = 1 / pixelsPerUnit,
            )
        }
    }
    val currentNextBrush by rememberUpdatedState(nextBrush)
    val stableNextBrush = remember { { currentNextBrush() } }
    InProgressStrokes(
        defaultBrush = defaultBrush,
        nextBrush = stableNextBrush,
        pointerEventToWorldTransform = pointerToCanvas,
        onStrokesFinished = onStrokesFinished,
    )
}
