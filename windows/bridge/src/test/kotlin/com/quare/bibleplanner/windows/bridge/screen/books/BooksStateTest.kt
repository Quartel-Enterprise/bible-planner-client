package com.quare.bibleplanner.windows.bridge.screen.books

import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.feature.books.presentation.model.BookFilterType
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BooksStateTest {
    @Test
    fun `GIVEN loaded books WHEN encoding them THEN writes the names the app reads`() {
        // Given
        val state = BooksState(
            loaded = LoadedBooksState(
                testament = BookTestamentFilter.All,
                searchQuery = "genese",
                highlightQuery = "Genesis",
                searchCorrection = SearchCorrectionState(
                    shownName = "Genesis",
                    typedQuery = "genese",
                    suggestions = listOf(
                        SearchSuggestionState(
                            bookId = "JOB",
                            name = "Job",
                        ),
                    ),
                ),
                referenceNotice = ReferenceNoticeState(
                    bookName = "Genesis",
                    chapterNumber = 1,
                    verseNumber = 99,
                    count = 31,
                ),
                showsGroups = false,
                groups = listOf(
                    BookGroupState(
                        key = "pentateuch",
                        books = listOf(
                            BookState(
                                id = "GEN",
                                name = "Genesis",
                                chapterProgressText = "25 / 50",
                                progress = 0.5f,
                                percentageText = "50%",
                                isCompleted = false,
                                isFavorite = true,
                            ),
                        ),
                    ),
                ),
                filteredBooks = listOf(
                    BookState(
                        id = "OBA",
                        name = "Obadiah",
                        chapterProgressText = "1 / 1",
                        progress = 1f,
                        percentageText = "100%",
                        isCompleted = true,
                        isFavorite = false,
                    ),
                ),
                filters = listOf(BookFilterType.OnlyRead, BookFilterType.Favorites),
                sortOrder = NameSortOrder.AlphabeticalDescending,
                layout = BookLayoutFormat.GridMedium,
            ),
        )

        // When
        val json = Json.encodeToString(BooksState.serializer(), state)

        // Then
        assertEquals(readContractLines("books-state.json").single(), json)
    }
}
