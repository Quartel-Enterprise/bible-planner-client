package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeBarEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("episode-bar-events.jsonl")

        // When
        val events = lines.map(::decode)

        // Then
        assertEquals(
            listOf(
                EpisodeBarEvent.Open,
                EpisodeBarEvent.PlayPause,
                EpisodeBarEvent.Close,
            ),
            events,
        )
    }

    private fun decode(line: String): EpisodeBarEvent = Json.decodeFromString(EpisodeBarEvent.serializer(), line)
}
