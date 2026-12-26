package com.quare.bibleplanner.windows.bridge.screen.editprofile

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EditNameEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("edit-name-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(EditNameEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf<EditNameEvent>(
                EditNameEvent.Save(name = "Ana Maria"),
                EditNameEvent.Cancel,
            ),
            events,
        )
    }
}
