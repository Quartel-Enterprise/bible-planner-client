package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class EpisodesEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("episodes-events.jsonl")

        // When
        val events = lines.map(::decode)

        // Then
        assertEquals(
            listOf(
                EpisodesEvent.Search("gen"),
                EpisodesEvent.SelectSuggestion(BookId.JOB),
                EpisodesEvent.SubmitSearch,
                EpisodesEvent.OpenEpisode(
                    bookId = BookId.GEN,
                    episodeNumber = 2,
                ),
                EpisodesEvent.OpenSeries(BookId.GEN),
                EpisodesEvent.Continue,
                EpisodesEvent.ContinueWithPro,
                EpisodesEvent.Retry,
                EpisodesEvent.OpenFilters,
                EpisodesEvent.DismissFilters,
                EpisodesEvent.ToggleFilter(EpisodeFilterType.InProgress),
                EpisodesEvent.OpenSort,
                EpisodesEvent.DismissSort,
                EpisodesEvent.SelectSortOrder(NameSortOrder.AlphabeticalAscending),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a book that does not exist WHEN decoding THEN it is refused`() {
        // Given
        val line = """{"type":"openSeries","bookId":"XYZ"}"""

        // When
        val result = runCatching { decode(line) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a filter that does not exist WHEN decoding THEN it is refused`() {
        // Given
        val line = """{"type":"toggleFilter","filter":"HalfHeard"}"""

        // When
        val result = runCatching { decode(line) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    private fun decode(line: String): EpisodesEvent = Json.decodeFromString(EpisodesEvent.serializer(), line)
}
