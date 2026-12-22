package com.quare.bibleplanner.core.verseannotations.domain.model

/*
 * Why: a null inkColor is the theme's own ink, never a fixed black, so a drawing stays legible in the dark theme. The
 * marker carries a highlight colour, which every platform already draws for both themes.
 */
data class NoteStroke(
    val strokeTool: NoteStrokeTool,
    val inkColor: HighlightColor?,
    val lineWidth: Double,
    val curveKind: NoteStrokeCurveKind,
    val strokePoints: List<NoteStrokePoint>,
)
