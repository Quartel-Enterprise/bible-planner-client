package com.quare.bibleplanner.core.verseannotations.domain.factory

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeCurveKind
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokePoint

private const val STEPS_PER_SEGMENT = 4

/*
 * Why: the points the line goes through, for a platform that draws or stores samples (androidx.ink, the web's canvas)
 * whatever the stroke holds. The spline is PencilKit's: uniform, cubic, and reaching its first and last control points,
 * which it does by mirroring the neighbour of each end.
 */
fun NoteStroke.toSampledPoints(): List<NoteStrokePoint> =
    if (curveKind == NoteStrokeCurveKind.SAMPLES || strokePoints.size < 2) {
        strokePoints
    } else {
        val lastSegment = strokePoints.lastIndex - 1
        (0..lastSegment).flatMap { segment ->
            val steps = if (segment == lastSegment) 0..STEPS_PER_SEGMENT else 0 until STEPS_PER_SEGMENT
            steps.map { step ->
                calculatePoint(
                    segment = segment,
                    fraction = step.toDouble() / STEPS_PER_SEGMENT,
                )
            }
        }
    }

private fun NoteStroke.calculatePoint(
    segment: Int,
    fraction: Double,
): NoteStrokePoint {
    val start = strokePoints[segment]
    val end = strokePoints[segment + 1]
    val previous = strokePoints.getOrNull(segment - 1)
    val next = strokePoints.getOrNull(segment + 2)
    return NoteStrokePoint(
        positionX = calculateSplineValue(
            previous = previous?.positionX ?: (2 * start.positionX - end.positionX),
            start = start.positionX,
            end = end.positionX,
            next = next?.positionX ?: (2 * end.positionX - start.positionX),
            fraction = fraction,
        ),
        positionY = calculateSplineValue(
            previous = previous?.positionY ?: (2 * start.positionY - end.positionY),
            start = start.positionY,
            end = end.positionY,
            next = next?.positionY ?: (2 * end.positionY - start.positionY),
            fraction = fraction,
        ),
        timeOffsetMillis = start.timeOffsetMillis +
            ((end.timeOffsetMillis - start.timeOffsetMillis) * fraction).toLong(),
        tipWidth = calculateValueBetween(
            start = start.tipWidth,
            end = end.tipWidth,
            fraction = fraction,
        ),
        tipHeight = calculateValueBetween(
            start = start.tipHeight,
            end = end.tipHeight,
            fraction = fraction,
        ),
        tipOpacity = calculateValueBetween(
            start = start.tipOpacity,
            end = end.tipOpacity,
            fraction = fraction,
        ),
        touchForce = calculateValueBetween(
            start = start.touchForce,
            end = end.touchForce,
            fraction = fraction,
        ),
        // Why: an angle halfway between 1 and 359 degrees is 0, not 180, so the nearer point's own is used.
        penAzimuth = if (fraction < 0.5) start.penAzimuth else end.penAzimuth,
        penAltitude = calculateValueBetween(
            start = start.penAltitude,
            end = end.penAltitude,
            fraction = fraction,
        ),
    )
}

private fun calculateSplineValue(
    previous: Double,
    start: Double,
    end: Double,
    next: Double,
    fraction: Double,
): Double {
    val square = fraction * fraction
    val cube = square * fraction
    val rest = 1 - fraction
    return (
        rest * rest * rest * previous +
            (3 * cube - 6 * square + 4) * start +
            (-3 * cube + 3 * square + 3 * fraction + 1) * end +
            cube * next
    ) / 6
}

private fun calculateValueBetween(
    start: Double?,
    end: Double?,
    fraction: Double,
): Double? = if (start == null || end == null) null else start + (end - start) * fraction
