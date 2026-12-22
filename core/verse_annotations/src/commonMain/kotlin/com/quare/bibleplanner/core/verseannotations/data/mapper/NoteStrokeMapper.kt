package com.quare.bibleplanner.core.verseannotations.data.mapper

import com.quare.bibleplanner.core.verseannotations.data.dto.NoteStrokeDto
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeCurveKind
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokePoint
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeTool
import kotlin.math.roundToInt

internal class NoteStrokeMapper {
    fun toDto(stroke: NoteStroke): NoteStrokeDto {
        val points = stroke.strokePoints
        return NoteStrokeDto(
            tool = if (stroke.strokeTool == NoteStrokeTool.MARKER) MARKER_KEY else PEN_KEY,
            color = stroke.inkColor?.key ?: INK_KEY,
            width = stroke.lineWidth.toUnits(LENGTH_SCALE),
            curve = if (stroke.curveKind == NoteStrokeCurveKind.SAMPLES) SAMPLES_KEY else SPLINE_KEY,
            x = points.map { it.positionX.toUnits(LENGTH_SCALE) }.toDeltas(),
            y = points.map { it.positionY.toUnits(LENGTH_SCALE) }.toDeltas(),
            timeOffsets = points.map { it.timeOffsetMillis.toInt() }.toDeltas(),
            tipWidths = points.toColumnOrNull(
                scale = LENGTH_SCALE,
                getValue = NoteStrokePoint::tipWidth,
            ),
            tipHeights = points.toColumnOrNull(
                scale = LENGTH_SCALE,
                getValue = NoteStrokePoint::tipHeight,
            ),
            tipOpacities = points.toColumnOrNull(
                scale = RATIO_SCALE,
                getValue = NoteStrokePoint::tipOpacity,
            ),
            touchForces = points.toColumnOrNull(
                scale = RATIO_SCALE,
                getValue = NoteStrokePoint::touchForce,
            ),
            azimuths = points.toColumnOrNull(
                scale = RATIO_SCALE,
                getValue = NoteStrokePoint::penAzimuth,
            ),
            altitudes = points.toColumnOrNull(
                scale = RATIO_SCALE,
                getValue = NoteStrokePoint::penAltitude,
            ),
        )
    }

    // Why: a colour this version doesn't know is drawn in the theme's ink rather than dropping the stroke.
    fun toDomain(dto: NoteStrokeDto): NoteStroke {
        val xs = dto.x.toValues(LENGTH_SCALE)
        val ys = dto.y.toValues(LENGTH_SCALE)
        val timeOffsets = dto.timeOffsets.runningFold(0, Int::plus).drop(1)
        val tipWidths = dto.tipWidths?.toValues(LENGTH_SCALE)
        val tipHeights = dto.tipHeights?.toValues(LENGTH_SCALE)
        val tipOpacities = dto.tipOpacities?.toValues(RATIO_SCALE)
        val touchForces = dto.touchForces?.toValues(RATIO_SCALE)
        val azimuths = dto.azimuths?.toValues(RATIO_SCALE)
        val altitudes = dto.altitudes?.toValues(RATIO_SCALE)
        return NoteStroke(
            strokeTool = if (dto.tool == MARKER_KEY) NoteStrokeTool.MARKER else NoteStrokeTool.PEN,
            inkColor = HighlightColor.fromKey(dto.color),
            lineWidth = dto.width / LENGTH_SCALE,
            curveKind = if (dto.curve == SPLINE_KEY) {
                NoteStrokeCurveKind.SPLINE_CONTROL_POINTS
            } else {
                NoteStrokeCurveKind.SAMPLES
            },
            strokePoints = xs.indices.map { index ->
                NoteStrokePoint(
                    positionX = xs[index],
                    positionY = ys[index],
                    timeOffsetMillis = timeOffsets[index].toLong(),
                    tipWidth = tipWidths?.get(index),
                    tipHeight = tipHeights?.get(index),
                    tipOpacity = tipOpacities?.get(index),
                    touchForce = touchForces?.get(index),
                    penAzimuth = azimuths?.get(index),
                    penAltitude = altitudes?.get(index),
                )
            },
        )
    }

    private fun List<NoteStrokePoint>.toColumnOrNull(
        scale: Double,
        getValue: (NoteStrokePoint) -> Double?,
    ): List<Int>? = mapNotNull(getValue)
        .takeIf { values -> values.isNotEmpty() && values.size == size }
        ?.map { value -> value.toUnits(scale) }
        ?.toDeltas()

    // Why: roundToInt throws on NaN and an infinite value has no place on the canvas, which one bad reading of a digitizer must not turn into a note that can't be saved.
    private fun Double.toUnits(scale: Double): Int = if (isFinite()) (this * scale).roundToInt() else 0

    private fun List<Int>.toDeltas(): List<Int> = mapIndexed { index, value ->
        if (index == 0) value else value - this[index - 1]
    }

    private fun List<Int>.toValues(scale: Double): List<Double> = runningFold(0, Int::plus).drop(1).map { it / scale }

    private companion object {
        const val PEN_KEY = "pen"
        const val MARKER_KEY = "marker"
        const val INK_KEY = "ink"
        const val SAMPLES_KEY = "samples"
        const val SPLINE_KEY = "spline"
        const val LENGTH_SCALE = 100.0
        const val RATIO_SCALE = 1000.0
    }
}
