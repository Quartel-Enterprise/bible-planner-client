package com.quare.bibleplanner.core.verseannotations.data.mapper

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStroke
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeCurveKind
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokePoint
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteStrokeTool
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.fake.drawingText
import com.quare.bibleplanner.core.verseannotations.fake.noteDrawing
import com.quare.bibleplanner.core.verseannotations.fake.penStroke
import com.quare.bibleplanner.core.verseannotations.fake.strokePoint
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class NoteDrawingCodecTest {
    private val codec = NoteDrawingCodec(NoteStrokeMapper())
    private val unsupported = NoteDrawingContent(
        drawingStatus = NoteDrawingStatus.UNSUPPORTED,
        drawing = null,
    )

    @Test
    fun `GIVEN a pen stroke with every value WHEN encoding and decoding it THEN comes back the same`() {
        // Given
        val stroke = penStroke(
            strokePoints = listOf(
                measuredPoint(
                    positionX = 12.34,
                    timeOffsetMillis = 0L,
                ),
                measuredPoint(
                    positionX = -5.01,
                    timeOffsetMillis = 8L,
                ),
                measuredPoint(
                    positionX = 300.5,
                    timeOffsetMillis = 17L,
                ),
            ),
        )

        // When
        val content = roundTrip(noteDrawing(listOf(stroke)))

        // Then
        assertEquals(
            expected = NoteDrawingContent(
                drawingStatus = NoteDrawingStatus.READY,
                drawing = noteDrawing(listOf(stroke)),
            ),
            actual = content,
        )
    }

    @Test
    fun `GIVEN marker strokes with highlight colours WHEN encoding and decoding them THEN come back the same`() {
        // Given
        val strokes = listOf(
            markerStroke(HighlightColor.Preset(PresetHighlightColor.YELLOW)),
            markerStroke(
                HighlightColor.Custom(
                    hue = 200,
                    saturation = 35,
                    lightness = 60,
                ),
            ),
        )

        // When
        val content = roundTrip(noteDrawing(strokes))

        // Then
        assertEquals(
            expected = strokes,
            actual = content.drawing?.strokes,
        )
    }

    @Test
    fun `GIVEN values finer than the format WHEN encoding and decoding THEN stay within its rounding`() {
        // Given
        val original = List(50) { index ->
            measuredPoint(
                positionX = index * PI,
                timeOffsetMillis = index * 8L,
            ).copy(
                positionY = -index / 7.0,
                touchForce = index / 13.0,
                penAzimuth = index / 9.0,
            )
        }

        // When
        val content = roundTrip(noteDrawing(listOf(penStroke(original))))

        // Then
        val decoded = assertNotNull(content.drawing).strokes.single().strokePoints
        assertEquals(
            expected = original.size,
            actual = decoded.size,
        )
        original.zip(decoded).forEach { (before, after) ->
            assertEquals(
                expected = before.positionX,
                actual = after.positionX,
                absoluteTolerance = LENGTH_TOLERANCE,
            )
            assertEquals(
                expected = before.positionY,
                actual = after.positionY,
                absoluteTolerance = LENGTH_TOLERANCE,
            )
            assertEquals(
                expected = assertNotNull(before.touchForce),
                actual = assertNotNull(after.touchForce),
                absoluteTolerance = RATIO_TOLERANCE,
            )
            assertEquals(
                expected = assertNotNull(before.penAzimuth),
                actual = assertNotNull(after.penAzimuth),
                absoluteTolerance = RATIO_TOLERANCE,
            )
        }
    }

    @Test
    fun `GIVEN a stroke in the theme ink WHEN encoding it THEN writes the fields the format documents`() {
        // Given
        val stroke = penStroke(
            strokePoints = listOf(
                strokePoint(
                    positionX = 12.0,
                    positionY = 40.0,
                ),
                strokePoint(
                    positionX = 12.85,
                    positionY = 39.88,
                    timeOffsetMillis = 8L,
                ),
                strokePoint(
                    positionX = 13.75,
                    positionY = 39.68,
                    timeOffsetMillis = 16L,
                ),
            ),
        )

        // When
        val text = codec.encode(
            drawing = noteDrawing(listOf(stroke)),
            updatedAtEpochMillis = UPDATED_AT,
        )

        // Then
        val file = Json.parseToJsonElement(text).jsonObject
        assertEquals(
            expected = 1,
            actual = file.getValue("version").jsonPrimitive.int,
        )
        assertEquals(
            expected = UPDATED_AT,
            actual = file.getValue("updated_at").jsonPrimitive.long,
        )
        assertEquals(
            expected = Json.parseToJsonElement(
                """{"tool":"pen","color":"ink","width":250,"curve":"spline",""" +
                    """"x":[1200,85,90],"y":[4000,-12,-20],"t":[0,8,8]}""",
            ),
            actual = file.getValue("strokes").jsonArray.single(),
        )
    }

    @Test
    fun `GIVEN a value only some points have WHEN encoding THEN leaves it out for the whole stroke`() {
        // Given
        val points = listOf(
            strokePoint(
                positionX = 1.0,
                positionY = 1.0,
            ).copy(
                touchForce = 1.0,
                tipWidth = 2.0,
            ),
            strokePoint(
                positionX = 2.0,
                positionY = 2.0,
            ).copy(tipWidth = 2.0),
        )

        // When
        val text = codec.encode(
            drawing = noteDrawing(listOf(penStroke(points))),
            updatedAtEpochMillis = UPDATED_AT,
        )

        // Then
        val stroke = Json
            .parseToJsonElement(text)
            .jsonObject
            .getValue("strokes")
            .jsonArray
            .single()
            .jsonObject
        assertFalse("f" in stroke)
        assertTrue("w" in stroke)
        assertEquals(
            expected = listOf(null, null),
            actual = codec
                .decode(text)
                .drawing
                ?.strokes
                ?.single()
                ?.strokePoints
                ?.map { it.touchForce },
        )
    }

    @Test
    fun `GIVEN strokes with no points WHEN encoding THEN writes only the ones with points`() {
        // Given
        val drawing = noteDrawing(listOf(penStroke(emptyList()), penStroke()))

        // When
        val content = roundTrip(drawing)

        // Then
        assertEquals(
            expected = listOf(penStroke()),
            actual = content.drawing?.strokes,
        )
    }

    @Test
    fun `GIVEN readings that are not a number WHEN encoding and decoding THEN keeps the stroke`() {
        // Given
        val points = listOf(
            measuredPoint(
                positionX = 1.0,
                timeOffsetMillis = 0L,
            ),
            measuredPoint(
                positionX = Double.NaN,
                timeOffsetMillis = 8L,
            ).copy(
                touchForce = Double.NaN,
                penAzimuth = Double.NaN,
            ),
        )

        // When
        val content = roundTrip(noteDrawing(listOf(penStroke(points))))

        // Then
        assertEquals(
            expected = NoteDrawingStatus.READY,
            actual = content.drawingStatus,
        )
        assertEquals(
            expected = points.size,
            actual = content.drawing
                ?.strokes
                ?.single()
                ?.strokePoints
                ?.size,
        )
    }

    @Test
    fun `GIVEN a canvas without a real size WHEN encoding THEN declares how far the strokes go`() {
        // Given
        val drawing = noteDrawing(
            listOf(
                penStroke(
                    listOf(
                        measuredPoint(
                            positionX = 12.0,
                            timeOffsetMillis = 0L,
                        ),
                    ),
                ),
            ),
        )
        val sizes = listOf(Double.NaN, 0.0)

        // When
        val storedSizes = sizes.map { size -> roundTrip(drawing.copy(canvasWidth = size)).drawing?.canvasWidth }

        // Then
        assertEquals(
            expected = listOf<Double?>(12.0, 12.0),
            actual = storedSizes,
        )
    }

    @Test
    fun `GIVEN a newer version WHEN decoding THEN is unsupported but still tells its timestamp`() {
        // Given
        val text = """{"version":2,"updated_at":$UPDATED_AT,"layers":[]}"""

        // When
        val content = codec.decode(text)

        // Then
        assertEquals(
            expected = unsupported,
            actual = content,
        )
        assertEquals(
            expected = UPDATED_AT,
            actual = codec.decodeUpdatedAt(text),
        )
    }

    @Test
    fun `GIVEN a newer version with the fields of this one WHEN decoding THEN is still unsupported`() {
        // Given
        val text = drawingText(UPDATED_AT).replaceFirst(
            oldValue = "\"version\":1",
            newValue = "\"version\":2",
        )

        // When
        val content = codec.decode(text)

        // Then
        assertEquals(
            expected = unsupported,
            actual = content,
        )
    }

    @Test
    fun `GIVEN damaged texts WHEN decoding them THEN each is unsupported`() {
        // Given
        val whole = drawingText(UPDATED_AT)
        val damagedTexts = listOf(
            "",
            "<html>Bad gateway</html>",
            whole.dropLast(20),
            whole.replaceFirst(
                oldValue = "\"y\":[200,",
                newValue = "\"y\":[",
            ),
        )

        // When
        val contents = damagedTexts.map(codec::decode)

        // Then
        assertEquals(
            expected = damagedTexts.map { unsupported },
            actual = contents,
        )
    }

    @Test
    fun `GIVEN a text that is not a drawing WHEN reading its timestamp THEN there is none`() {
        // Given
        val text = "<html>Bad gateway</html>"

        // When
        val updatedAt = codec.decodeUpdatedAt(text)

        // Then
        assertNull(updatedAt)
    }

    @Test
    fun `GIVEN fields this version does not know WHEN decoding THEN ignores them`() {
        // Given
        val file = Json.parseToJsonElement(drawingText(UPDATED_AT)).jsonObject
        val extra = "future" to Json.parseToJsonElement("[1,2]")
        val strokes = file.getValue("strokes").jsonArray.map { JsonObject(it.jsonObject + extra) }
        val text = JsonObject(file + extra + ("strokes" to JsonArray(strokes))).toString()

        // When
        val content = codec.decode(text)

        // Then
        assertEquals(
            expected = NoteDrawingContent(
                drawingStatus = NoteDrawingStatus.READY,
                drawing = noteDrawing(),
            ),
            actual = content,
        )
    }

    @Test
    fun `GIVEN a colour this version does not know WHEN decoding THEN draws it in the theme ink`() {
        // Given
        val text = drawingText(UPDATED_AT).replaceFirst(
            oldValue = "\"ink\"",
            newValue = "\"glitter\"",
        )

        // When
        val content = codec.decode(text)

        // Then
        assertEquals(
            expected = listOf(penStroke()),
            actual = content.drawing?.strokes,
        )
    }

    @Test
    fun `GIVEN a full margin note WHEN encoding it THEN stays far below the size the account takes`() {
        // Given
        val strokes = List(100) { strokeIndex ->
            penStroke(
                List(60) { pointIndex ->
                    val angle = (strokeIndex + pointIndex) / 6.0
                    NoteStrokePoint(
                        positionX = strokeIndex * 3 + pointIndex * 0.7 + sin(angle),
                        positionY = strokeIndex * 2 + sin(angle) * 9,
                        timeOffsetMillis = pointIndex * 8L,
                        tipWidth = 2.5 + sin(angle),
                        tipHeight = 2.5 + sin(angle),
                        tipOpacity = 1.0,
                        touchForce = 1 + sin(angle) / 2,
                        penAzimuth = 1 + sin(angle) / 5,
                        penAltitude = 1 + sin(angle) / 8,
                    )
                },
            )
        }

        // When
        val text = codec.encode(
            drawing = noteDrawing(strokes),
            updatedAtEpochMillis = UPDATED_AT,
        )

        // Then
        assertTrue(
            actual = text.encodeToByteArray().size < MEGABYTE / 3,
            message = "The drawing takes ${text.length} bytes",
        )
    }

    private fun roundTrip(drawing: NoteDrawing): NoteDrawingContent = codec.decode(
        codec.encode(
            drawing = drawing,
            updatedAtEpochMillis = UPDATED_AT,
        ),
    )

    private fun markerStroke(color: HighlightColor): NoteStroke = NoteStroke(
        strokeTool = NoteStrokeTool.MARKER,
        inkColor = color,
        lineWidth = 14.0,
        curveKind = NoteStrokeCurveKind.SAMPLES,
        strokePoints = penStroke().strokePoints,
    )

    private fun measuredPoint(
        positionX: Double,
        timeOffsetMillis: Long,
    ): NoteStrokePoint = NoteStrokePoint(
        positionX = positionX,
        positionY = 40.07,
        timeOffsetMillis = timeOffsetMillis,
        tipWidth = 2.51,
        tipHeight = 2.49,
        tipOpacity = 0.875,
        touchForce = 1.234,
        penAzimuth = -1.571,
        penAltitude = 0.785,
    )

    private companion object {
        const val UPDATED_AT = 1_766_361_600_000L
        const val LENGTH_TOLERANCE = 0.0051
        const val RATIO_TOLERANCE = 0.00051
        const val MEGABYTE = 1_048_576
    }
}
