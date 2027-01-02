package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ConnectionTroubleEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("connection-trouble-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ConnectionTroubleEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ConnectionTroubleEvent.Retry,
                ConnectionTroubleEvent.Fix,
                ConnectionTroubleEvent.ReturnedFromFix,
                ConnectionTroubleEvent.Dismiss,
            ),
            events,
        )
    }
}
