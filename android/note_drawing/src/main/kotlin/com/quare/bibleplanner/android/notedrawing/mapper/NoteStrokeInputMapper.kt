package com.quare.bibleplanner.android.notedrawing.mapper

import androidx.ink.brush.InputToolType
import androidx.ink.strokes.StrokeInput
import com.quare.bibleplanner.core.verseannotations.domain.factory.toSampledPoints
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeCurveKind
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokePoint
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeTool
import kotlin.math.PI

private const val FORCE_PER_PRESSURE = 4.0
private const val UPRIGHT_RADIANS = PI / 2
private const val FULL_TURN_RADIANS = 2 * PI

/*
 * Why: docs/architecture/note-drawing-format.md says how each value maps. A batch throws on a repeated position and
 * time, on a time that goes back, on an angle out of range and on a value only some inputs carry, all of which rounding
 * or another platform can bring, so they are settled here.
 */
internal fun NoteStroke.toStrokeInputs(): List<StrokeInput> {
    val points = toSampledPoints()
    val hasForce = points.all { point -> point.touchForce != null }
    val hasAltitude = points.all { point -> point.penAltitude != null }
    val hasAzimuth = points.all { point -> point.penAzimuth != null }
    var latestTimeMillis = 0L
    return points
        .map { point ->
            latestTimeMillis = maxOf(latestTimeMillis, point.timeOffsetMillis)
            StrokeInput().apply {
                update(
                    x = point.positionX.toFloat(),
                    y = point.positionY.toFloat(),
                    elapsedTimeMillis = latestTimeMillis,
                    // Why: only a pen reports how hard it presses, and the pen's brush reads the pressure of a pen alone.
                    toolType = if (hasForce) InputToolType.STYLUS else InputToolType.TOUCH,
                    pressure = point.touchForce?.takeIf { hasForce }?.toPressure() ?: StrokeInput.NO_PRESSURE,
                    tiltRadians = point.penAltitude?.takeIf { hasAltitude }?.toTilt() ?: StrokeInput.NO_TILT,
                    orientationRadians = point.penAzimuth?.takeIf { hasAzimuth }?.toOrientation()
                        ?: StrokeInput.NO_ORIENTATION,
                )
            }
        }.distinctBy { input ->
            Triple(
                first = input.x,
                second = input.y,
                third = input.elapsedTimeMillis,
            )
        }
}

internal fun List<StrokeInput>.toNoteStroke(
    strokeTool: NoteStrokeTool,
    inkColor: HighlightColor?,
    lineWidth: Double,
): NoteStroke = NoteStroke(
    strokeTool = strokeTool,
    inkColor = inkColor,
    lineWidth = lineWidth,
    curveKind = NoteStrokeCurveKind.SAMPLES,
    strokePoints = map { input ->
        NoteStrokePoint(
            positionX = input.x.toDouble(),
            positionY = input.y.toDouble(),
            timeOffsetMillis = input.elapsedTimeMillis,
            tipWidth = null,
            tipHeight = null,
            tipOpacity = null,
            touchForce = if (input.isFromPen() && input.hasPressure) input.pressure * FORCE_PER_PRESSURE else null,
            penAzimuth = if (input.isFromPen() && input.hasOrientation) input.orientationRadians.toDouble() else null,
            penAltitude = if (input.isFromPen() && input.hasTilt) UPRIGHT_RADIANS - input.tiltRadians else null,
        )
    },
)

// Why: a finger reports a pressure too, made up by the screen; stored, it would come back as a pen that presses hard.
private fun StrokeInput.isFromPen(): Boolean = toolType == InputToolType.STYLUS

private fun Double.toPressure(): Float = (this / FORCE_PER_PRESSURE).coerceIn(0.0, 1.0).toFloat()

private fun Double.toTilt(): Float = (UPRIGHT_RADIANS - this).coerceIn(0.0, UPRIGHT_RADIANS).toFloat()

// Why: an angle a hair under a full turn becomes a full turn as a Float, which a batch refuses.
private fun Double.toOrientation(): Float =
    mod(FULL_TURN_RADIANS).toFloat().takeIf { angle -> angle < FULL_TURN_RADIANS.toFloat() } ?: 0f
