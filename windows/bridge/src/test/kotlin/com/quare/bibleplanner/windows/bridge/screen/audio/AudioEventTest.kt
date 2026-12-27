package com.quare.bibleplanner.windows.bridge.screen.audio

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AudioEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("audio-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(AudioEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                AudioEvent.Position(
                    take = 7,
                    position = 1750,
                    isAdvancing = true,
                ),
                AudioEvent.Ended(playbackId = 3),
                AudioEvent.Failed(
                    playbackId = 3,
                    isFileUnreadable = true,
                ),
                AudioEvent.Press(button = MediaButton.Next),
            ),
            events,
        )
    }
}
