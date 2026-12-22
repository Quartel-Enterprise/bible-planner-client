package com.quare.bibleplanner.core.verseannotations.domain.model

/*
 * Why: the strokes as they stand (what the eraser took is simply gone), in a canvas of a declared size, so a drawing
 * made in the phone's sheet scales to a tablet's margin.
 */
data class NoteDrawing(
    val canvasWidth: Double,
    val canvasHeight: Double,
    val strokes: List<NoteStroke>,
)
