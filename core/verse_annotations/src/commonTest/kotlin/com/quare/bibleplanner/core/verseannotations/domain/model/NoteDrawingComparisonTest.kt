package com.quare.bibleplanner.core.verseannotations.domain.model

import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteDrawingCodec
import com.quare.bibleplanner.core.verseannotations.data.mapper.NoteStrokeMapper
import com.quare.bibleplanner.core.verseannotations.fake.noteDrawing
import com.quare.bibleplanner.core.verseannotations.fake.penStroke
import com.quare.bibleplanner.core.verseannotations.fake.strokePoint
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

internal class NoteDrawingComparisonTest {
    private val codec = NoteDrawingCodec(NoteStrokeMapper())
    private val yellow = HighlightColor.Preset(PresetHighlightColor.YELLOW)
    private val markerStroke = penStroke().copy(
        strokeTool = NoteStrokeTool.MARKER,
        inkColor = yellow,
        lineWidth = 14.0,
    )
    private val written = noteDrawing(listOf(penStroke(), markerStroke))

    @Test
    fun `GIVEN an equal drawing WHEN comparing THEN is the same writing`() {
        // Given
        val received = noteDrawing(listOf(penStroke(), markerStroke))

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertTrue(isSame)
    }

    @Test
    fun `GIVEN lengths finer than a hundredth WHEN comparing with the stored drawing THEN is the same writing`() {
        // Given
        val points = List(200) { index ->
            measuredPoint(
                positionX = index * PI,
                positionY = -index / 7.0,
            )
        }
        val saved = NoteDrawing(
            canvasWidth = 1000 / 3.0,
            canvasHeight = 700 / 3.0,
            strokes = listOf(
                penStroke(points).copy(lineWidth = 8 / 3.0),
                markerStroke.copy(
                    inkColor = HighlightColor.Custom(
                        hue = 200,
                        saturation = 35,
                        lightness = 60,
                    ),
                    curveKind = NoteStrokeCurveKind.SAMPLES,
                    strokePoints = points.reversed(),
                ),
            ),
        )
        val received = storeAndRead(saved)

        // When
        val isSame = received.isSameWritingAs(saved)

        // Then
        assertNotEquals(
            illegal = saved,
            actual = received,
        )
        assertTrue(isSame)
    }

    @Test
    fun `GIVEN another canvas height WHEN comparing THEN is the same writing`() {
        // Given
        val received = written.copy(canvasHeight = written.canvasHeight + 100)

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertTrue(isSame)
    }

    @Test
    fun `GIVEN points with other pen readings WHEN comparing THEN is the same writing`() {
        // Given
        val received = written.withLastStroke { stroke ->
            stroke.copy(
                strokePoints = stroke.strokePoints.map { point ->
                    measuredPoint(
                        positionX = point.positionX,
                        positionY = point.positionY,
                    ).copy(timeOffsetMillis = point.timeOffsetMillis + 5)
                },
            )
        }

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertTrue(isSame)
    }

    @Test
    fun `GIVEN two drawings without strokes WHEN comparing THEN are the same writing`() {
        // Given
        val received = noteDrawing(emptyList())
        val empty = noteDrawing(emptyList())

        // When
        val isSame = received.isSameWritingAs(empty)

        // Then
        assertTrue(isSame)
    }

    @Test
    fun `GIVEN one stroke more WHEN comparing THEN is another drawing`() {
        // Given
        val received = written.copy(strokes = written.strokes + penStroke())

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertFalse(isSame)
    }

    @Test
    fun `GIVEN one stroke fewer WHEN comparing THEN is another drawing`() {
        // Given
        val received = written.copy(strokes = written.strokes.dropLast(1))

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertFalse(isSame)
    }

    @Test
    fun `GIVEN a stroke moved sideways WHEN comparing THEN is another drawing`() {
        // Given
        val received = written.withLastPoint { it.copy(positionX = it.positionX + VISIBLE_MOVE) }

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertFalse(isSame)
    }

    @Test
    fun `GIVEN a stroke moved up WHEN comparing THEN is another drawing`() {
        // Given
        val received = written.withLastPoint { it.copy(positionY = it.positionY - VISIBLE_MOVE) }

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertFalse(isSame)
    }

    @Test
    fun `GIVEN a stroke of another tool WHEN comparing THEN is another drawing`() {
        // Given
        val received = written.withLastStroke { it.copy(strokeTool = NoteStrokeTool.PEN) }

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertFalse(isSame)
    }

    @Test
    fun `GIVEN a stroke of another colour WHEN comparing THEN is another drawing`() {
        // Given
        val received = written.withLastStroke {
            it.copy(inkColor = HighlightColor.Preset(PresetHighlightColor.PINK))
        }

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertFalse(isSame)
    }

    @Test
    fun `GIVEN a stroke in the theme ink instead of a colour WHEN comparing THEN is another drawing`() {
        // Given
        val received = written.withLastStroke { it.copy(inkColor = null) }

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertFalse(isSame)
    }

    @Test
    fun `GIVEN a stroke of another line width WHEN comparing THEN is another drawing`() {
        // Given
        val received = written.withLastStroke { it.copy(lineWidth = it.lineWidth + VISIBLE_MOVE) }

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertFalse(isSame)
    }

    @Test
    fun `GIVEN a stroke of another curve kind WHEN comparing THEN is another drawing`() {
        // Given
        val received = written.withLastStroke { it.copy(curveKind = NoteStrokeCurveKind.SAMPLES) }

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertFalse(isSame)
    }

    @Test
    fun `GIVEN a stroke with one point more WHEN comparing THEN is another drawing`() {
        // Given
        val received = written.withLastStroke { it.copy(strokePoints = it.strokePoints + it.strokePoints.last()) }

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertFalse(isSame)
    }

    @Test
    fun `GIVEN another canvas width WHEN comparing THEN is another drawing`() {
        // Given
        val received = written.copy(canvasWidth = written.canvasWidth + 1)

        // When
        val isSame = received.isSameWritingAs(written)

        // Then
        assertFalse(isSame)
    }

    private fun storeAndRead(drawing: NoteDrawing): NoteDrawing {
        val text = codec.encode(
            drawing = drawing,
            updatedAtEpochMillis = 1L,
        )
        return assertNotNull(codec.decode(text).drawing)
    }

    private fun NoteDrawing.withLastStroke(change: (NoteStroke) -> NoteStroke): NoteDrawing =
        copy(strokes = strokes.dropLast(1) + change(strokes.last()))

    private fun NoteDrawing.withLastPoint(change: (NoteStrokePoint) -> NoteStrokePoint): NoteDrawing =
        withLastStroke { stroke ->
            stroke.copy(strokePoints = stroke.strokePoints.dropLast(1) + change(stroke.strokePoints.last()))
        }

    private fun measuredPoint(
        positionX: Double,
        positionY: Double,
    ): NoteStrokePoint = strokePoint(
        positionX = positionX,
        positionY = positionY,
    ).copy(
        tipWidth = 7 / 3.0,
        tipHeight = 8 / 3.0,
        tipOpacity = 2 / 3.0,
        touchForce = 4 / 3.0,
        penAzimuth = PI / 3,
        penAltitude = PI / 4,
    )

    private companion object {
        const val VISIBLE_MOVE = 0.5
    }
}
