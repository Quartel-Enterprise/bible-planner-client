package com.quare.bibleplanner.core.verseannotations.domain.model

import kotlin.math.abs

// Why: the stored format rounds lengths to a hundredth, so a drawing read back is never equal to the one just saved.
private const val STORED_LENGTH_TOLERANCE = 0.02

/*
 * Why: a canvas someone writes on reads its own drawing back after each save, and loading that one again would drop its
 * undo and the stroke under the pen.
 */
fun NoteDrawing.isSameWritingAs(other: NoteDrawing): Boolean = canvasWidth.isStoredAs(other.canvasWidth) &&
    strokes.size == other.strokes.size &&
    strokes.zip(other.strokes).all { (stroke, otherStroke) -> stroke.isSameWritingAs(otherStroke) }

private fun NoteStroke.isSameWritingAs(other: NoteStroke): Boolean = strokeTool == other.strokeTool &&
    inkColor?.key == other.inkColor?.key &&
    curveKind == other.curveKind &&
    lineWidth.isStoredAs(other.lineWidth) &&
    strokePoints.size == other.strokePoints.size &&
    strokePoints.zip(other.strokePoints).all { (point, otherPoint) ->
        point.positionX.isStoredAs(otherPoint.positionX) && point.positionY.isStoredAs(otherPoint.positionY)
    }

private fun Double.isStoredAs(other: Double): Boolean = abs(this - other) <= STORED_LENGTH_TOLERANCE
