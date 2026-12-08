package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class AnchorDtoSerializerTest {
    private val json = Json

    @Test
    fun `GIVEN a line anchor with a fraction WHEN reading it THEN keeps the line and the fraction`() {
        // Given
        val anchor = """{"line": 4, "at": 0.15}"""

        // When
        val dto = json.decodeFromString(AnchorDtoSerializer, anchor)

        // Then
        assertEquals(
            LineAnchorDto(
                line = 4,
                at = 0.15,
            ),
            dto,
        )
    }

    @Test
    fun `GIVEN a line anchor without a fraction WHEN reading it THEN points at the start of the line`() {
        // Given
        val anchor = """{"line": 4}"""

        // When
        val dto = json.decodeFromString(AnchorDtoSerializer, anchor)

        // Then
        assertEquals(
            LineAnchorDto(
                line = 4,
                at = 0.0,
            ),
            dto,
        )
    }

    @Test
    fun `GIVEN the end anchor WHEN reading it THEN is the end`() {
        // Given
        val anchor = "\"end\""

        // When
        val dto = json.decodeFromString(AnchorDtoSerializer, anchor)

        // Then
        assertEquals(EndAnchorDto, dto)
    }

    @Test
    fun `GIVEN an anchor field WHEN reading it through the anchor type THEN uses the anchor serializer`() {
        // Given
        val anchor = "\"end\""

        // When
        val dto = json.decodeFromString(AnchorDto.serializer(), anchor)

        // Then
        assertEquals(EndAnchorDto, dto)
    }

    @Test
    fun `GIVEN a string other than end WHEN reading it THEN fails`() {
        // Given
        val anchor = "\"start\""

        // When
        val result = runCatching { json.decodeFromString(AnchorDtoSerializer, anchor) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a bare number WHEN reading it THEN fails`() {
        // Given
        val anchor = "12.5"

        // When
        val result = runCatching { json.decodeFromString(AnchorDtoSerializer, anchor) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a line anchor with a null fraction WHEN reading it THEN points at the start of the line`() {
        // Given
        val anchor = """{"line": 4, "at": null}"""

        // When
        val dto = json.decodeFromString(AnchorDtoSerializer, anchor)

        // Then
        assertEquals(
            LineAnchorDto(
                line = 4,
                at = 0.0,
            ),
            dto,
        )
    }

    @Test
    fun `GIVEN a line anchor with a text line WHEN reading it THEN fails as a serialization error`() {
        // Given
        val anchor = """{"line": "four"}"""

        // When
        val result = runCatching { json.decodeFromString(AnchorDtoSerializer, anchor) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a line anchor with a text fraction WHEN reading it THEN fails as a serialization error`() {
        // Given
        val anchor = """{"line": 4, "at": "half"}"""

        // When
        val result = runCatching { json.decodeFromString(AnchorDtoSerializer, anchor) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN an object without a line WHEN reading it THEN fails`() {
        // Given
        val anchor = """{"at": 0.5}"""

        // When
        val result = runCatching { json.decodeFromString(AnchorDtoSerializer, anchor) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN an array WHEN reading it THEN fails`() {
        // Given
        val anchor = "[4, 0.5]"

        // When
        val result = runCatching { json.decodeFromString(AnchorDtoSerializer, anchor) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a line anchor WHEN writing it THEN writes the line and the fraction`() {
        // Given
        val anchor = LineAnchorDto(
            line = 6,
            at = 0.5,
        )

        // When
        val written = json.encodeToString(AnchorDtoSerializer, anchor)

        // Then
        assertEquals("""{"line":6,"at":0.5}""", written)
    }

    @Test
    fun `GIVEN the end anchor WHEN writing it THEN writes the end string`() {
        // Given
        val anchor = EndAnchorDto

        // When
        val written = json.encodeToString(AnchorDtoSerializer, anchor)

        // Then
        assertEquals("\"end\"", written)
    }
}
