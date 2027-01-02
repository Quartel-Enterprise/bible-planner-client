package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PlayerEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("player-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(PlayerEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                PlayerEvent.PlayPause,
                PlayerEvent.PreviousVerse,
                PlayerEvent.NextVerse,
                PlayerEvent.PreviousChapter,
                PlayerEvent.NextChapter,
                PlayerEvent.Seek(fraction = 0.5f),
                PlayerEvent.SkipBy(
                    seconds = -5,
                    isRepeat = true,
                ),
                PlayerEvent.SetSpeed(speed = 1.25f),
                PlayerEvent.SetSleepTimer(option = ListeningSleepTimerOption.END_OF_CHAPTER),
                PlayerEvent.SetAutoNext(isOn = true),
                PlayerEvent.SetWordHighlight(isOn = false),
                PlayerEvent.Solve,
                PlayerEvent.Unlock,
                PlayerEvent.Back,
            ),
            events,
        )
    }
}
