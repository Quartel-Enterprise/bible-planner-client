package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MiniPlayerEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event`() {
        // Given
        val lines = readContractLines("mini-player-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(MiniPlayerEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                MiniPlayerEvent.Open,
                MiniPlayerEvent.PlayPause,
                MiniPlayerEvent.NextVerse,
                MiniPlayerEvent.Solve,
                MiniPlayerEvent.Unlock,
                MiniPlayerEvent.Close,
            ),
            events,
        )
    }
}
