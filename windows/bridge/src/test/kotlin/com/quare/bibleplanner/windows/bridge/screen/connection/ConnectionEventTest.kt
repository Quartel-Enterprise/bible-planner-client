package com.quare.bibleplanner.windows.bridge.screen.connection

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ConnectionEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("connection-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ConnectionEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ConnectionEvent.ChangeFailureScreen(isShown = true),
                ConnectionEvent.Login,
                ConnectionEvent.Understand,
                ConnectionEvent.OpenTrouble(ConnectionCause.Server),
                ConnectionEvent.Watch(
                    watch = 3,
                    cause = ConnectionCause.CaptivePortal,
                    isCostly = true,
                ),
                ConnectionEvent.Unwatch(watch = 3),
            ),
            events,
        )
    }
}
