package com.quare.bibleplanner.core.verseannotations.domain.factory

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeCurveKind
import com.quare.bibleplanner.core.verseannotations.fake.penStroke
import com.quare.bibleplanner.core.verseannotations.fake.strokePoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

internal class NoteStrokeOutlineFactoryTest {
    private val curvedPoints = listOf(
        strokePoint(
            positionX = 10.0,
            positionY = 20.0,
            timeOffsetMillis = 0L,
        ),
        strokePoint(
            positionX = 30.0,
            positionY = 5.0,
            timeOffsetMillis = 7L,
        ),
        strokePoint(
            positionX = 45.0,
            positionY = 60.0,
            timeOffsetMillis = 7L,
        ),
        strokePoint(
            positionX = 80.0,
            positionY = 33.0,
            timeOffsetMillis = 21L,
        ),
    )

    @Test
    fun `GIVEN samples WHEN sampling the stroke THEN gives them as they are`() {
        // Given
        val stroke = penStroke(
            strokePoints = curvedPoints,
            curveKind = NoteStrokeCurveKind.SAMPLES,
        )

        // When
        val points = stroke.toSampledPoints()

        // Then
        assertEquals(
            expected = curvedPoints,
            actual = points,
        )
    }

    @Test
    fun `GIVEN splines of none and one control point WHEN sampling them THEN gives what they hold`() {
        // Given
        val held = listOf(emptyList(), curvedPoints.take(1))

        // When
        val sampled = held.map { penStroke(it).toSampledPoints() }

        // Then
        assertEquals(
            expected = held,
            actual = sampled,
        )
    }

    @Test
    fun `GIVEN splines WHEN sampling them THEN go from the first control point to the last`() {
        // Given
        val strokes = (2..curvedPoints.size).map { size -> penStroke(curvedPoints.take(size)) }

        // When
        val sampled = strokes.map { it.toSampledPoints() }

        // Then
        strokes.zip(sampled).forEach { (stroke, points) ->
            assertTrue(points.size > stroke.strokePoints.size)
            listOf(
                stroke.strokePoints.first() to points.first(),
                stroke.strokePoints.last() to points.last(),
            ).forEach { (control, point) ->
                assertEquals(
                    expected = control.positionX,
                    actual = point.positionX,
                    absoluteTolerance = TOLERANCE,
                )
                assertEquals(
                    expected = control.positionY,
                    actual = point.positionY,
                    absoluteTolerance = TOLERANCE,
                )
                assertEquals(
                    expected = control.timeOffsetMillis,
                    actual = point.timeOffsetMillis,
                )
            }
        }
    }

    @Test
    fun `GIVEN evenly spaced control points on a line WHEN sampling THEN stays on it and moves forward`() {
        // Given
        val stroke = penStroke(
            List(5) { index ->
                strokePoint(
                    positionX = index * 10.0,
                    positionY = index * 20.0 + 3,
                )
            },
        )

        // When
        val points = stroke.toSampledPoints()

        // Then
        points.forEach { point ->
            assertEquals(
                expected = point.positionX * 2 + 3,
                actual = point.positionY,
                absoluteTolerance = TOLERANCE,
            )
        }
        assertTrue(points.zipWithNext().all { (before, after) -> after.positionX > before.positionX })
    }

    @Test
    fun `GIVEN control points in time order WHEN sampling THEN time never goes back`() {
        // Given
        val stroke = penStroke(curvedPoints)

        // When
        val times = stroke.toSampledPoints().map { it.timeOffsetMillis }

        // Then
        assertEquals(
            expected = times.sorted(),
            actual = times,
        )
    }

    @Test
    fun `GIVEN control points with a tip width WHEN sampling THEN it goes from one to the next`() {
        // Given
        val stroke = penStroke(
            listOf(
                curvedPoints[0].copy(tipWidth = 2.0),
                curvedPoints[1].copy(tipWidth = 4.0),
            ),
        )

        // When
        val points = stroke.toSampledPoints()

        // Then
        val widths = points.map { assertNotNull(it.tipWidth) }
        assertEquals(
            expected = 2.0,
            actual = widths.first(),
        )
        assertEquals(
            expected = 4.0,
            actual = widths.last(),
        )
        assertEquals(
            expected = widths.sorted(),
            actual = widths,
        )
        assertTrue(points.all { it.touchForce == null })
    }

    @Test
    fun `GIVEN azimuths on each side of a full turn WHEN sampling THEN never points the other way`() {
        // Given
        val azimuths = setOf(0.02, 6.26)
        val stroke = penStroke(
            curvedPoints.take(2).zip(azimuths) { point, azimuth -> point.copy(penAzimuth = azimuth) },
        )

        // When
        val points = stroke.toSampledPoints()

        // Then
        assertEquals(
            expected = azimuths,
            actual = points.map { it.penAzimuth }.toSet(),
        )
    }

    private companion object {
        const val TOLERANCE = 0.000001
    }
}
