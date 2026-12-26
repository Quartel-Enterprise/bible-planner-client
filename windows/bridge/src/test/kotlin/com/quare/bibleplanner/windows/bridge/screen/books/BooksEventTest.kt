package com.quare.bibleplanner.windows.bridge.screen.books

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

internal class BooksEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("books-events.jsonl")

        // When
        val events = lines.map(::decode)

        // Then
        assertEquals(
            listOf(
                BooksEvent.Search("gen"),
                BooksEvent.SelectSuggestion(BookId.JOB),
                BooksEvent.SelectTestament(BookTestamentFilter.NewTestament),
                BooksEvent.OpenFilters,
                BooksEvent.DismissFilters,
                BooksEvent.ToggleFilter(BookFilterType.OnlyUnread),
                BooksEvent.OpenSort,
                BooksEvent.DismissSort,
                BooksEvent.SelectSortOrder(NameSortOrder.AlphabeticalAscending),
                BooksEvent.SelectLayout(BookLayoutFormat.List),
                BooksEvent.OpenBook(BookId.GEN),
                BooksEvent.ToggleFavorite(BookId.GEN),
                BooksEvent.OpenPassage(title = "Genesis 1:3"),
                BooksEvent.SubmitSearch,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a book that does not exist WHEN decoding THEN it is refused`() {
        // Given
        val line = """{"type":"openBook","bookId":"XYZ"}"""

        // When
        val result = runCatching { decode(line) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN a filter that does not exist WHEN decoding THEN it is refused`() {
        // Given
        val line = """{"type":"toggleFilter","filter":"OnlyHalfRead"}"""

        // When
        val result = runCatching { decode(line) }

        // Then
        assertIs<SerializationException>(result.exceptionOrNull())
    }

    private fun decode(line: String): BooksEvent = Json.decodeFromString(BooksEvent.serializer(), line)
}
