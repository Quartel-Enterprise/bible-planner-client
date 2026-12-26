package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.reader.ChapterLinkState
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReaderListeningStateTest {
    @Test
    fun `GIVEN a chapter playing after another WHEN encoding the state THEN writes the names the app reads`() {
        // Given
        val state = ReaderListeningState(
            isAvailable = true,
            session = listeningSession,
            finishedChapter = ChapterLinkState(
                bookId = "GEN",
                chapterNumber = 2,
            ),
            playingChapter = ChapterLinkState(
                bookId = "GEN",
                chapterNumber = 3,
            ),
        )

        // When
        val json = Json.encodeToString(ReaderListeningState.serializer(), state)

        // Then
        assertEquals(readContractLines("reader-listening-state.json").single(), json)
    }
}
