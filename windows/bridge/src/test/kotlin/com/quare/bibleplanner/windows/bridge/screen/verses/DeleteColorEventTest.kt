package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DeleteColorEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("delete-color-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(DeleteColorEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                DeleteColorEvent.Delete(keepsHighlights = true),
                DeleteColorEvent.Cancel,
            ),
            events,
        )
    }
}
