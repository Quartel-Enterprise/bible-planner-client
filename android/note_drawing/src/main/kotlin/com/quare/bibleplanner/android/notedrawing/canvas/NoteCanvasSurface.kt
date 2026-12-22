package com.quare.bibleplanner.android.notedrawing.canvas

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.ink.strokes.Stroke
import com.quare.bibleplanner.android.notedrawing.mapper.createInkBrush
import com.quare.bibleplanner.android.notedrawing.mapper.toNoteStroke
import com.quare.bibleplanner.android.notedrawing.model.NoteCanvasTool
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeTool
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor

private const val PEN_WIDTH = 2.5
private const val MARKER_WIDTH = 14.0
private val markerColor = HighlightColor.Preset(PresetHighlightColor.YELLOW)

// Why: isPenOnly leaves the fingers alone, so over a margin they still scroll the chapter and tap the note.
@Composable
internal fun NoteCanvasSurface(
    state: NoteCanvasState,
    canvasWidth: Double,
    isPenOnly: Boolean,
    getCanvasHeight: (NoteStroke) -> Double,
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
    val onStrokeFinish by rememberUpdatedState { inkStroke: Stroke ->
        val isMarker = inkStroke.brush.family == markerBrush.family
        val noteStroke = inkStroke.toNoteStroke(
            strokeTool = if (isMarker) NoteStrokeTool.MARKER else NoteStrokeTool.PEN,
            inkColor = markerColor.takeIf { isMarker },
        )
        inkStrokes.put(
            noteStroke = noteStroke,
            inkStroke = inkStroke,
        )
        state.addStroke(
            noteStroke = noteStroke,
            canvasWidth = canvasWidth,
            canvasHeight = getCanvasHeight(noteStroke),
        )
    }
    val wetStroke = remember { WetStroke() }
    Box(
        modifier = modifier
            .eraserInput(
                state = state,
                inkStrokes = inkStrokes,
                pixelsPerUnit = pixelsPerUnit,
                isErasing = { change ->
                    change.isEraserEnd() ||
                        (state.selectedTool == NoteCanvasTool.ERASER && (!isPenOnly || change.isPen()))
                },
            ).drawingInput(
                wetStroke = wetStroke,
                pixelsPerUnit = pixelsPerUnit,
                isPenOnly = isPenOnly,
                nextBrush = { selectedBrush },
                onStrokeFinish = { inkStroke -> onStrokeFinish(inkStroke) },
            ),
    ) {
        NoteStrokesSurface(
            modifier = Modifier.matchParentSize(),
            noteStrokes = state.noteDrawing?.strokes.orEmpty(),
            inkStrokes = inkStrokes,
            pixelsPerUnit = pixelsPerUnit,
        )
        WetStrokeSurface(
            modifier = Modifier.matchParentSize(),
            wetStroke = wetStroke,
            pixelsPerUnit = pixelsPerUnit,
        )
    }
}
