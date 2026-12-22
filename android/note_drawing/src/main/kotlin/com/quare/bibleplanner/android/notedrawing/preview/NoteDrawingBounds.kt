package com.quare.bibleplanner.android.notedrawing.preview

import androidx.compose.ui.geometry.Rect
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing

// Why: the part of the canvas with ink on it, in canvas units, so a small preview shows the words and not blank paper.
internal fun NoteDrawing.calculateInkBounds(): Rect? = strokes
    .flatMap { stroke ->
        val halfWidth = stroke.lineWidth / 2
        stroke.strokePoints.map { point ->
            Rect(
                left = (point.positionX - halfWidth).toFloat(),
                top = (point.positionY - halfWidth).toFloat(),
                right = (point.positionX + halfWidth).toFloat(),
                bottom = (point.positionY + halfWidth).toFloat(),
            )
        }
    }.reduceOrNull { bounds, pointBounds ->
        Rect(
            left = minOf(bounds.left, pointBounds.left),
            top = minOf(bounds.top, pointBounds.top),
            right = maxOf(bounds.right, pointBounds.right),
            bottom = maxOf(bounds.bottom, pointBounds.bottom),
        )
    }
