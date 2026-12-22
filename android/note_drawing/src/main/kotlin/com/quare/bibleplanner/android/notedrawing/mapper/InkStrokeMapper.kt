package com.quare.bibleplanner.android.notedrawing.mapper

import androidx.compose.ui.graphics.Color
import androidx.ink.brush.Brush
import androidx.ink.brush.SelfOverlap
import androidx.ink.brush.StockBrushes
import androidx.ink.brush.compose.createWithComposeColor
import androidx.ink.strokes.MutableStrokeInputBatch
import androidx.ink.strokes.Stroke
import com.quare.bibleplanner.android.designsystem.highlight.toBackgroundColor
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeTool

// Why: how far apart, in canvas units, two points must be to be told apart: a third of a pixel on a phone.
private const val BRUSH_EPSILON = 0.1f
private const val MARKER_INK_ALPHA = 0.3f

fun NoteStroke.toInkStroke(themeInkColor: Color): Stroke = Stroke(
    brush = createInkBrush(
        strokeTool = strokeTool,
        inkColor = inkColor,
        lineWidth = lineWidth,
        themeInkColor = themeInkColor,
    ),
    inputs = MutableStrokeInputBatch().add(toStrokeInputs()),
)

fun Stroke.toNoteStroke(
    strokeTool: NoteStrokeTool,
    inkColor: HighlightColor?,
): NoteStroke = List(inputs.size, inputs::get).toNoteStroke(
    strokeTool = strokeTool,
    inkColor = inkColor,
    lineWidth = brush.size.toDouble(),
)

internal fun createInkBrush(
    strokeTool: NoteStrokeTool,
    inkColor: HighlightColor?,
    lineWidth: Double,
    themeInkColor: Color,
): Brush = Brush.createWithComposeColor(
    family = when (strokeTool) {
        NoteStrokeTool.PEN -> StockBrushes.pressurePen()

        // Why: the default darkens where a stroke crosses itself only from Android 14 on; this one looks alike on all.
        NoteStrokeTool.MARKER -> StockBrushes.highlighter(selfOverlap = SelfOverlap.DISCARD)
    },
    color = when (strokeTool) {
        NoteStrokeTool.PEN -> inkColor?.toBackgroundColor()?.copy(alpha = 1f) ?: themeInkColor
        NoteStrokeTool.MARKER -> inkColor?.toBackgroundColor() ?: themeInkColor.copy(alpha = MARKER_INK_ALPHA)
    },
    size = lineWidth.toFloat().coerceAtLeast(BRUSH_EPSILON),
    epsilon = BRUSH_EPSILON,
)
