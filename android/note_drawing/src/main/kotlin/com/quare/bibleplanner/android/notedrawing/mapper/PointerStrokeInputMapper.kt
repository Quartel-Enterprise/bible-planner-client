package com.quare.bibleplanner.android.notedrawing.mapper

import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.ink.brush.InputToolType
import androidx.ink.strokes.StrokeInput
import kotlin.math.PI

private const val UPRIGHT_RADIANS = (PI / 2).toFloat()
private const val FULL_TURN_RADIANS = (2 * PI).toFloat()
private const val INK_ORIENTATION_OFFSET_RADIANS = (2.5 * PI).toFloat()

/*
 * Why: the position comes from the change, which is already in the canvas's own coordinates, and the pen's pressure and
 * angles from the event, which is the only one to carry them. Each move brings the points the screen read since the
 * last frame; Compose may leave out one it can't use, and then the two histories no longer match. The pointer stays with
 * the canvas once down, so a point past its edge is kept on the edge, where it can still be seen and erased.
 */
internal fun PointerInputChange.toStrokeInputs(
    motionEvent: MotionEvent,
    pointerIndex: Int,
    strokeStartMillis: Long,
    pixelsPerUnit: Float,
    canvasSize: Size,
): List<StrokeInput> {
    val history = historical.takeIf { it.size == motionEvent.historySize }.orEmpty()
    val historyInputs = history.mapIndexed { historyIndex, historicalChange ->
        createStrokeInput(
            position = historicalChange.position.toOffsetInside(canvasSize) / pixelsPerUnit,
            elapsedTimeMillis = historicalChange.uptimeMillis - strokeStartMillis,
            isPen = motionEvent.isPen(pointerIndex),
            readAxis = { axis -> motionEvent.getHistoricalAxisValue(axis, pointerIndex, historyIndex) },
        )
    }
    return historyInputs + createStrokeInput(
        position = position.toOffsetInside(canvasSize) / pixelsPerUnit,
        elapsedTimeMillis = uptimeMillis - strokeStartMillis,
        isPen = motionEvent.isPen(pointerIndex),
        readAxis = { axis -> motionEvent.getAxisValue(axis, pointerIndex) },
    )
}

// Why: the ink refuses a point that repeats the last one or goes back in time, which some screens do report.
internal fun List<StrokeInput>.dropInvalidAfter(previousInput: StrokeInput?): List<StrokeInput> {
    var lastInput = previousInput
    return filter { input ->
        val isValid = input.canFollow(lastInput)
        if (isValid) lastInput = input
        isValid
    }
}

private fun StrokeInput.canFollow(previousInput: StrokeInput?): Boolean = when {
    previousInput == null -> elapsedTimeMillis >= 0
    elapsedTimeMillis != previousInput.elapsedTimeMillis -> elapsedTimeMillis > previousInput.elapsedTimeMillis
    else -> x != previousInput.x || y != previousInput.y
}

internal fun Offset.toOffsetInside(canvasSize: Size): Offset = Offset(
    x = x.coerceIn(0f, canvasSize.width),
    y = y.coerceIn(0f, canvasSize.height),
)

private fun MotionEvent.isPen(pointerIndex: Int): Boolean = getToolType(pointerIndex) == MotionEvent.TOOL_TYPE_STYLUS

private fun createStrokeInput(
    position: Offset,
    elapsedTimeMillis: Long,
    isPen: Boolean,
    readAxis: (Int) -> Float,
): StrokeInput = StrokeInput().apply {
    if (isPen) {
        update(
            x = position.x,
            y = position.y,
            elapsedTimeMillis = elapsedTimeMillis,
            toolType = InputToolType.STYLUS,
            pressure = readAxis(MotionEvent.AXIS_PRESSURE).coerceIn(0f, 1f),
            tiltRadians = readAxis(MotionEvent.AXIS_TILT).coerceIn(0f, UPRIGHT_RADIANS),
            orientationRadians = readAxis(MotionEvent.AXIS_ORIENTATION).toInkOrientation(),
        )
    } else {
        update(
            x = position.x,
            y = position.y,
            elapsedTimeMillis = elapsedTimeMillis,
            toolType = InputToolType.TOUCH,
        )
    }
}

// Why: Android measures the azimuth from the top of the screen, from minus half a turn; the ink, from its right side.
private fun Float.toInkOrientation(): Float =
    (this + INK_ORIENTATION_OFFSET_RADIANS).mod(FULL_TURN_RADIANS).takeIf { it < FULL_TURN_RADIANS } ?: 0f
