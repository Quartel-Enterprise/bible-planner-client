package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.test.assertTrue

private const val COLOR_TOLERANCE = 0.02f

// A drawn color may be a rounding away from the one asked for.
internal fun assertSimilarColor(
    expected: Color,
    actual: Color,
) {
    assertTrue(
        abs(expected.red - actual.red) < COLOR_TOLERANCE &&
            abs(expected.green - actual.green) < COLOR_TOLERANCE &&
            abs(expected.blue - actual.blue) < COLOR_TOLERANCE,
        "expected $expected, drew $actual",
    )
}
