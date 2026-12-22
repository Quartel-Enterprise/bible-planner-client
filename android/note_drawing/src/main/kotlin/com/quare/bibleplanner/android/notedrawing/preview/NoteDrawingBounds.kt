package com.quare.bibleplanner.android.notedrawing.preview

import androidx.compose.ui.geometry.Rect
import com.quare.bibleplanner.core.verseannotations.domain.factory.toSampledPoints
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing

/*
 * Why: the part of the canvas with ink on it, in canvas units, so a small preview shows the words and not blank paper.
 * It follows the points the stroke is drawn through, since a spline's curve can pass outside its own points.
 */
internal fun NoteDrawing.calculateInkBounds(): Rect? {
    var left = Double.POSITIVE_INFINITY
    var top = Double.POSITIVE_INFINITY
    var right = Double.NEGATIVE_INFINITY
    var bottom = Double.NEGATIVE_INFINITY
    strokes.forEach { stroke ->
        val halfWidth = stroke.lineWidth / 2
        stroke.toSampledPoints().forEach { point ->
            left = minOf(left, point.positionX - halfWidth)
            top = minOf(top, point.positionY - halfWidth)
            right = maxOf(right, point.positionX + halfWidth)
            bottom = maxOf(bottom, point.positionY + halfWidth)
        }
    }
    return if (left > right) {
        null
    } else {
        Rect(
            left = left.toFloat(),
            top = top.toFloat(),
            right = right.toFloat(),
            bottom = bottom.toFloat(),
        )
    }
}
