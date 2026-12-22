package com.quare.bibleplanner.android.notedrawing.preview

import androidx.compose.ui.geometry.Rect
import com.quare.bibleplanner.android.notedrawing.createNoteDrawing
import com.quare.bibleplanner.android.notedrawing.createNoteStroke
import com.quare.bibleplanner.android.notedrawing.createNoteStrokePoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class NoteDrawingBoundsTest {
    @Test
    fun `GIVEN two strokes WHEN measuring the ink THEN covers both with the width of their lines`() {
        // Given
        val drawing = createNoteDrawing(
            createNoteStroke(
                strokePoints = listOf(
                    createNoteStrokePoint(
                        positionX = 10.0,
                        positionY = 20.0,
                    ),
                ),
                lineWidth = 2.0,
            ),
            createNoteStroke(
                strokePoints = listOf(
                    createNoteStrokePoint(
                        positionX = 50.0,
                        positionY = 5.0,
                    ),
                ),
                lineWidth = 4.0,
            ),
        )

        // When
        val bounds = drawing.calculateInkBounds()

        // Then
        assertEquals(
            Rect(
                left = 9f,
                top = 3f,
                right = 52f,
                bottom = 21f,
            ),
            bounds,
        )
    }

    @Test
    fun `GIVEN no strokes WHEN measuring the ink THEN has no bounds`() {
        // Given
        val drawing = createNoteDrawing()

        // When
        val bounds = drawing.calculateInkBounds()

        // Then
        assertNull(bounds)
    }
}
