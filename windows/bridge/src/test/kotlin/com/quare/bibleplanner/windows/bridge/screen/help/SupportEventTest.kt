package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SupportEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event`() {
        // Given
        val lines = readContractLines("support-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(SupportEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                SupportEvent.Write,
                SupportEvent.WhatsApp,
                SupportEvent.Copy,
                SupportEvent.Cancel,
            ),
            events,
        )
    }
}
