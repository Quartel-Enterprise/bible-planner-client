package com.quare.bibleplanner.android.notedrawing.mapper

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.ink.brush.InputToolType
import androidx.ink.strokes.StrokeInput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class PointerStrokeInputMapperTest {
    @Test
    fun `GIVEN no earlier point WHEN points arrive in order THEN keeps them all`() {
        // Given
        val points = listOf(
            createPoint(
                positionX = 1f,
                elapsedTimeMillis = 0,
            ),
            createPoint(
                positionX = 1f,
                elapsedTimeMillis = 8,
            ),
            createPoint(
                positionX = 2f,
                elapsedTimeMillis = 8,
            ),
        )

        // When
        val validPoints = points.dropInvalidAfter(previousInput = null)

        // Then
        assertEquals(points, validPoints)
    }

    @Test
    fun `GIVEN an earlier point WHEN it is repeated THEN drops the repeated one`() {
        // Given
        val previousPoint = createPoint(
            positionX = 1f,
            elapsedTimeMillis = 8,
        )
        val nextPoint = createPoint(
            positionX = 2f,
            elapsedTimeMillis = 16,
        )

        // When
        val validPoints = listOf(
            createPoint(
                positionX = 1f,
                elapsedTimeMillis = 8,
            ),
            nextPoint,
        ).dropInvalidAfter(previousPoint)

        // Then
        assertEquals(listOf(nextPoint), validPoints)
    }

    @Test
    fun `GIVEN points out of order WHEN one goes back in time THEN drops it and goes on from the last kept one`() {
        // Given
        val firstPoint = createPoint(
            positionX = 1f,
            elapsedTimeMillis = 16,
        )
        val latePoint = createPoint(
            positionX = 2f,
            elapsedTimeMillis = 8,
        )
        val lastPoint = createPoint(
            positionX = 3f,
            elapsedTimeMillis = 24,
        )

        // When
        val validPoints = listOf(firstPoint, latePoint, lastPoint).dropInvalidAfter(previousInput = null)

        // Then
        assertEquals(listOf(firstPoint, lastPoint), validPoints)
    }

    @Test
    fun `GIVEN a point read before the stroke began WHEN it comes first THEN drops it`() {
        // Given
        val earlyPoint = createPoint(
            positionX = 1f,
            elapsedTimeMillis = -4,
        )

        // When
        val validPoints = listOf(earlyPoint).dropInvalidAfter(previousInput = null)

        // Then
        assertTrue(validPoints.isEmpty())
    }

    @Test
    fun `GIVEN points past the edges of the canvas WHEN moving them inside THEN leaves them on the nearest edge`() {
        // Given
        val canvasSize = Size(
            width = 100f,
            height = 50f,
        )
        val points = listOf(
            Offset(
                x = 40f,
                y = 80f,
            ),
            Offset(
                x = -5f,
                y = 20f,
            ),
        )

        // When
        val insidePoints = points.map { point -> point.toOffsetInside(canvasSize) }

        // Then
        assertEquals(
            expected = listOf(
                Offset(
                    x = 40f,
                    y = 50f,
                ),
                Offset(
                    x = 0f,
                    y = 20f,
                ),
            ),
            actual = insidePoints,
        )
    }

    private fun createPoint(
        positionX: Float,
        elapsedTimeMillis: Long,
    ): StrokeInput = StrokeInput().apply {
        update(
            x = positionX,
            y = 0f,
            elapsedTimeMillis = elapsedTimeMillis,
            toolType = InputToolType.TOUCH,
        )
    }
}
