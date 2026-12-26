package com.quare.bibleplanner.windows.bridge.screen.versions

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PendingUpdatesEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("pending-bible-updates-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(PendingUpdatesEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                PendingUpdatesEvent.Toggle("NVI"),
                PendingUpdatesEvent.Update,
                PendingUpdatesEvent.Dismiss,
            ),
            events,
        )
    }
}
