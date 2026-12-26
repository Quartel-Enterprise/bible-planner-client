package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class WatchEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("watch-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(WatchEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                WatchEvent.ChangeCode(text = "k7m 2qd"),
                WatchEvent.Connect,
                WatchEvent.Cancel,
            ),
            events,
        )
    }
}
