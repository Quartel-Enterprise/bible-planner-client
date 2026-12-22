package com.quare.bibleplanner.android.notedrawing.mapper

import androidx.ink.brush.InputToolType
import androidx.ink.strokes.StrokeInput
import com.quare.bibleplanner.android.notedrawing.createNoteStroke
import com.quare.bibleplanner.android.notedrawing.createNoteStrokePoint
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class NoteStrokeInputMapperTest {
    @Test
    fun `GIVEN a pen stroke WHEN converting to ink and back THEN keeps every value`() {
        // Given
        val stroke = createNoteStroke(
            strokePoints = listOf(
                createNoteStrokePoint(
                    positionX = 10.0,
                    positionY = 20.0,
                    timeOffsetMillis = 0,
                    touchForce = 1.0,
                    penAzimuth = 0.5,
                    penAltitude = 1.0,
                ),
                createNoteStrokePoint(
                    positionX = 12.5,
                    positionY = 24.5,
                    timeOffsetMillis = 8,
                    touchForce = 2.0,
                    penAzimuth = 0.75,
                    penAltitude = 1.25,
                ),
            ),
        )

        // When
        val convertedStroke = stroke.toStrokeInputs().toNoteStroke(
            strokeTool = stroke.strokeTool,
            inkColor = stroke.inkColor,
            lineWidth = stroke.lineWidth,
        )

        // Then
        assertEquals(stroke.strokePoints.size, convertedStroke.strokePoints.size)
        stroke.strokePoints.zip(convertedStroke.strokePoints).forEach { (expected, actual) ->
            assertClose(expected.positionX, actual.positionX)
            assertClose(expected.positionY, actual.positionY)
            assertEquals(expected.timeOffsetMillis, actual.timeOffsetMillis)
            assertClose(expected.touchForce, actual.touchForce)
            assertClose(expected.penAzimuth, actual.penAzimuth)
            assertClose(expected.penAltitude, actual.penAltitude)
        }
    }

    @Test
    fun `GIVEN a stroke with no force WHEN converting to ink THEN is a touch without pressure`() {
        // Given
        val stroke = createNoteStroke()

        // When
        val input = stroke.toStrokeInputs().single()

        // Then
        assertEquals(InputToolType.TOUCH, input.toolType)
        assertFalse(input.hasPressure)
    }

    @Test
    fun `GIVEN a finger stroke with pressure WHEN converting from ink THEN stores no force`() {
        // Given
        val input = StrokeInput().apply {
            update(
                x = 1f,
                y = 2f,
                elapsedTimeMillis = 0,
                toolType = InputToolType.TOUCH,
                pressure = 1f,
            )
        }

        // When
        val stroke = listOf(input).toNoteStroke(
            strokeTool = createNoteStroke().strokeTool,
            inkColor = null,
            lineWidth = 2.0,
        )

        // Then
        assertNull(stroke.strokePoints.single().touchForce)
    }

    @Test
    fun `GIVEN a value only some points have WHEN converting to ink THEN no input has it`() {
        // Given
        val stroke = createNoteStroke(
            strokePoints = listOf(
                createNoteStrokePoint(touchForce = 1.0),
                createNoteStrokePoint(positionX = 5.0),
            ),
        )

        // When
        val inputs = stroke.toStrokeInputs()

        // Then
        assertTrue(inputs.none(StrokeInput::hasPressure))
    }

    @Test
    fun `GIVEN a repeated point and a time that goes back WHEN converting to ink THEN drops one and holds the time`() {
        // Given
        val stroke = createNoteStroke(
            strokePoints = listOf(
                createNoteStrokePoint(timeOffsetMillis = 10),
                createNoteStrokePoint(timeOffsetMillis = 10),
                createNoteStrokePoint(
                    positionX = 5.0,
                    timeOffsetMillis = 4,
                ),
            ),
        )

        // When
        val times = stroke.toStrokeInputs().map(StrokeInput::elapsedTimeMillis)

        // Then
        assertEquals(listOf(10L, 10L), times)
    }

    @Test
    fun `GIVEN values out of the range of ink WHEN converting to ink THEN brings them into it`() {
        // Given
        val stroke = createNoteStroke(
            strokePoints = listOf(
                createNoteStrokePoint(
                    touchForce = 6.0,
                    penAzimuth = -PI / 2,
                    penAltitude = 2.0,
                ),
            ),
        )

        // When
        val input = stroke.toStrokeInputs().single()

        // Then
        assertEquals(1f, input.pressure)
        assertEquals(0f, input.tiltRadians)
        assertEquals((3 * PI / 2).toFloat(), input.orientationRadians)
    }

    private fun assertClose(
        expected: Double?,
        actual: Double?,
    ) {
        assertEquals(
            expected = expected ?: Double.NaN,
            actual = actual ?: Double.NaN,
            absoluteTolerance = TOLERANCE,
        )
    }

    private companion object {
        const val TOLERANCE = 0.001
    }
}
