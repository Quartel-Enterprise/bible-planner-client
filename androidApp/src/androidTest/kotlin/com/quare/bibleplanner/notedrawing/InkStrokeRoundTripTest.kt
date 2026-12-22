package com.quare.bibleplanner.notedrawing

import androidx.compose.ui.graphics.Color
import com.quare.bibleplanner.android.notedrawing.mapper.toInkStroke
import com.quare.bibleplanner.android.notedrawing.mapper.toNoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeCurveKind
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokePoint
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeTool
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A stroke through androidx.ink itself and back. Here and not in the module's unit tests because a batch of inputs
 * lives in native code, which a Mac's JVM can't load.
 */
internal class InkStrokeRoundTripTest {
    @Test
    fun `GIVEN a pen stroke WHEN converting to ink and back THEN keeps the points the force and the angles`() {
        // Given
        val stroke = createStroke(
            strokeTool = NoteStrokeTool.PEN,
            inkColor = null,
            curveKind = NoteStrokeCurveKind.SAMPLES,
        )

        // When
        val convertedStroke = stroke.toInkStroke(Color.Black).toNoteStroke(
            strokeTool = stroke.strokeTool,
            inkColor = stroke.inkColor,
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
        assertClose(stroke.lineWidth, convertedStroke.lineWidth)
    }

    @Test
    fun `GIVEN a marker stroke of an Apple device WHEN converting to ink THEN has a shape along its curve`() {
        // Given
        val stroke = createStroke(
            strokeTool = NoteStrokeTool.MARKER,
            inkColor = HighlightColor.Preset(PresetHighlightColor.YELLOW),
            curveKind = NoteStrokeCurveKind.SPLINE_CONTROL_POINTS,
        )

        // When
        val inkBounds = stroke.toInkStroke(Color.Black).shape.computeBoundingBox()

        // Then
        assertTrue(inkBounds != null && inkBounds.width > stroke.lineWidth)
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

    private fun createStroke(
        strokeTool: NoteStrokeTool,
        inkColor: HighlightColor?,
        curveKind: NoteStrokeCurveKind,
    ): NoteStroke = NoteStroke(
        strokeTool = strokeTool,
        inkColor = inkColor,
        lineWidth = 3.0,
        curveKind = curveKind,
        strokePoints = List(POINT_COUNT) { index ->
            NoteStrokePoint(
                positionX = 10.0 + index * 6,
                positionY = 20.0 + index * index,
                timeOffsetMillis = index * 8L,
                tipWidth = null,
                tipHeight = null,
                tipOpacity = null,
                touchForce = 1.0 + index * 0.1,
                penAzimuth = 0.5,
                penAltitude = 1.0,
            )
        },
    )

    private companion object {
        const val POINT_COUNT = 8
        const val TOLERANCE = 0.001
    }
}
