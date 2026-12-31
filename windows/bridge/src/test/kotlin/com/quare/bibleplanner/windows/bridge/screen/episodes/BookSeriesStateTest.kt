package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookSeriesStateTest {
    @Test
    fun `GIVEN the series of a book WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = BookSeriesState(
            isVisible = true,
            isComingSoon = false,
            loaded = LoadedBookSeriesState(
                bookId = "GEN",
                imageUrl = "https://example.com/gen.webp",
                areCoverAnimationsEnabled = true,
                finishedCount = 0,
                episodeCount = 4,
                percent = 0,
                isFinished = false,
                continueAction = ContinueActionState(
                    episodeNumber = 1,
                    kind = ContinueEpisodeKind.START,
                ),
                isStarting = true,
            ),
        )

        // When
        val json = Json.encodeToString(BookSeriesState.serializer(), state)

        // Then
        assertEquals(readContractLines("book-series-state.json").single(), json)
    }
}
