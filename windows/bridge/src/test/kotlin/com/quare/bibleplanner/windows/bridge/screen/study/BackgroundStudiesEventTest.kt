package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BackgroundStudiesEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its key`() {
        // Given
        val lines = readContractLines("background-studies-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(BackgroundStudiesEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                BackgroundStudiesEvent.Open(key = "a"),
                BackgroundStudiesEvent.Dismiss(key = "a"),
            ),
            events,
        )
    }
}
