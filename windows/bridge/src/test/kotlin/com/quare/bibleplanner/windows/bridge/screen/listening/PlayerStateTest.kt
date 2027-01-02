package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.reader.ChapterLinkState
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PlayerStateTest {
    @Test
    fun `GIVEN a chapter playing WHEN encoding the player THEN writes the names the app reads`() {
        // Given
        val state = PlayerState(
            session = listeningSession,
            previous = ChapterLinkState(
                bookId = "GEN",
                chapterNumber = 2,
            ),
            next = ChapterLinkState(
                bookId = "GEN",
                chapterNumber = 4,
            ),
            speed = 1.25f,
            speeds = listOf(0.75f, 1.25f),
            sleepTimer = SleepTimerState(
                option = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                remaining = "14:59",
            ),
            isAutoNextOn = true,
            isWordHighlightOn = false,
            canSkip = true,
            skipKeys = listOf(
                SkipKeyState(
                    key = "left",
                    seconds = -5,
                ),
            ),
        )

        // When
        val json = Json.encodeToString(PlayerState.serializer(), state)

        // Then
        assertEquals(readContractLines("player-state.json").single(), json)
    }
}
