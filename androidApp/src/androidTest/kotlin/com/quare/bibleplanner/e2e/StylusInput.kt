package com.quare.bibleplanner.e2e

import android.app.Activity
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.semantics.SemanticsNode
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage

private const val MOVE_COUNT = 8
private const val MOVE_MILLIS = 16L

// Compose's own input injection only makes fingers and mice, so the events go in through the window, as the system's do.
internal fun SemanticsNode.strokeWithStylus(
    from: Offset,
    to: Offset,
    isCancelled: Boolean = false,
) {
    val start = positionInWindow + from
    val end = positionInWindow + to
    val moves = (1..MOVE_COUNT).map { step ->
        MotionEvent.ACTION_MOVE to lerp(
            start = start,
            stop = end,
            fraction = step / MOVE_COUNT.toFloat(),
        )
    }
    val lastAction = if (isCancelled) MotionEvent.ACTION_CANCEL else MotionEvent.ACTION_UP
    sendStylusEvents(listOf(MotionEvent.ACTION_DOWN to start) + moves + (lastAction to end))
}

internal fun SemanticsNode.tapWithStylus(at: Offset) {
    val point = positionInWindow + at
    sendStylusEvents(listOf(MotionEvent.ACTION_DOWN to point, MotionEvent.ACTION_UP to point))
}

internal fun SemanticsNode.pressStylus(at: Offset) {
    sendStylusEvents(listOf(MotionEvent.ACTION_DOWN to positionInWindow + at))
}

internal fun SemanticsNode.liftStylus(at: Offset) {
    sendStylusEvents(listOf(MotionEvent.ACTION_UP to positionInWindow + at))
}

private fun sendStylusEvents(events: List<Pair<Int, Offset>>) {
    val downTime = SystemClock.uptimeMillis()
    InstrumentationRegistry.getInstrumentation().runOnMainSync {
        val activity: Activity = ActivityLifecycleMonitorRegistry
            .getInstance()
            .getActivitiesInStage(Stage.RESUMED)
            .single()
        events.forEachIndexed { index, (action, position) ->
            val event = MotionEvent.obtain(
                downTime,
                downTime + index * MOVE_MILLIS,
                action,
                1,
                arrayOf(
                    MotionEvent.PointerProperties().apply {
                        id = 0
                        toolType = MotionEvent.TOOL_TYPE_STYLUS
                    },
                ),
                arrayOf(
                    MotionEvent.PointerCoords().apply {
                        x = position.x
                        y = position.y
                        pressure = 1f
                        size = 1f
                    },
                ),
                0,
                0,
                1f,
                1f,
                0,
                0,
                InputDevice.SOURCE_STYLUS,
                0,
            )
            activity.window.decorView.dispatchTouchEvent(event)
            event.recycle()
        }
    }
}
