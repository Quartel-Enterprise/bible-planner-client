package com.quare.bibleplanner.feature.books.presentation.utils

import com.quare.bibleplanner.feature.books.fixture.booksUiState
import com.quare.bibleplanner.feature.books.presentation.model.BookLayoutFormat
import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksListKey
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BooksListKeyMapperTest {
    @Test
    fun `GIVEN the books still loading WHEN getting the list key THEN uses the search grid`() {
        // Given
        val state = BooksUiState.Loading

        // When
        val current = state.toListKey()

        // Then
        assertEquals(BooksListKey.SEARCH_GRID, current)
    }

    @Test
    fun `GIVEN a search in the grid with the old testament WHEN getting the list key THEN uses the search grid`() {
        // Given
        val state = successState(
            testamentFilter = BookTestamentFilter.OldTestament,
            layoutFormat = BookLayoutFormat.Grid,
            shouldShowTestamentToggle = false,
        )

        // When
        val current = state.toListKey()

        // Then
        assertEquals(BooksListKey.SEARCH_GRID, current)
    }

    @Test
    fun `GIVEN a search in the list with the new testament WHEN getting the list key THEN uses the search list`() {
        // Given
        val state = successState(
            testamentFilter = BookTestamentFilter.NewTestament,
            layoutFormat = BookLayoutFormat.List,
            shouldShowTestamentToggle = false,
        )

        // When
        val current = state.toListKey()

        // Then
        assertEquals(BooksListKey.SEARCH_LIST, current)
    }

    @Test
    fun `GIVEN all testaments in the grid WHEN getting the list key THEN uses the all testaments grid state`() {
        // Given
        val state = successState(
            testamentFilter = BookTestamentFilter.All,
            layoutFormat = BookLayoutFormat.Grid,
            shouldShowTestamentToggle = true,
        )

        // When
        val current = state.toListKey()

        // Then
        assertEquals(BooksListKey.ALL_TESTAMENTS_GRID, current)
    }

    @Test
    fun `GIVEN all testaments in the list WHEN getting the list key THEN uses the all testaments list state`() {
        // Given
        val state = successState(
            testamentFilter = BookTestamentFilter.All,
            layoutFormat = BookLayoutFormat.List,
            shouldShowTestamentToggle = true,
        )

        // When
        val current = state.toListKey()

        // Then
        assertEquals(BooksListKey.ALL_TESTAMENTS_LIST, current)
    }

    @Test
    fun `GIVEN the old testament in the grid WHEN getting the list key THEN uses the old testament grid state`() {
        // Given
        val state = successState(
            testamentFilter = BookTestamentFilter.OldTestament,
            layoutFormat = BookLayoutFormat.Grid,
            shouldShowTestamentToggle = true,
        )

        // When
        val current = state.toListKey()

        // Then
        assertEquals(BooksListKey.OLD_TESTAMENT_GRID, current)
    }

    @Test
    fun `GIVEN the old testament in the list WHEN getting the list key THEN uses the old testament list state`() {
        // Given
        val state = successState(
            testamentFilter = BookTestamentFilter.OldTestament,
            layoutFormat = BookLayoutFormat.List,
            shouldShowTestamentToggle = true,
        )

        // When
        val current = state.toListKey()

        // Then
        assertEquals(BooksListKey.OLD_TESTAMENT_LIST, current)
    }

    @Test
    fun `GIVEN the new testament in the grid WHEN getting the list key THEN uses the new testament grid state`() {
        // Given
        val state = successState(
            testamentFilter = BookTestamentFilter.NewTestament,
            layoutFormat = BookLayoutFormat.Grid,
            shouldShowTestamentToggle = true,
        )

        // When
        val current = state.toListKey()

        // Then
        assertEquals(BooksListKey.NEW_TESTAMENT_GRID, current)
    }

    @Test
    fun `GIVEN the new testament in the list WHEN getting the list key THEN uses the new testament list state`() {
        // Given
        val state = successState(
            testamentFilter = BookTestamentFilter.NewTestament,
            layoutFormat = BookLayoutFormat.List,
            shouldShowTestamentToggle = true,
        )

        // When
        val current = state.toListKey()

        // Then
        assertEquals(BooksListKey.NEW_TESTAMENT_LIST, current)
    }

    @Test
    fun `GIVEN all testaments in the medium grid WHEN getting the list key THEN uses the grid state`() {
        // Given
        val state = successState(
            testamentFilter = BookTestamentFilter.All,
            layoutFormat = BookLayoutFormat.GridMedium,
            shouldShowTestamentToggle = true,
        )

        // When
        val current = state.toListKey()

        // Then
        assertEquals(BooksListKey.ALL_TESTAMENTS_GRID, current)
    }

    @Test
    fun `GIVEN all testaments in the dense grid WHEN getting the list key THEN uses the grid state`() {
        // Given
        val state = successState(
            testamentFilter = BookTestamentFilter.All,
            layoutFormat = BookLayoutFormat.GridDense,
            shouldShowTestamentToggle = true,
        )

        // When
        val current = state.toListKey()

        // Then
        assertEquals(BooksListKey.ALL_TESTAMENTS_GRID, current)
    }

    private fun successState(
        testamentFilter: BookTestamentFilter,
        layoutFormat: BookLayoutFormat,
        shouldShowTestamentToggle: Boolean,
    ): BooksUiState.Success = booksUiState().copy(
        selectedTestamentFilter = testamentFilter,
        layoutFormat = layoutFormat,
        shouldShowTestamentToggle = shouldShowTestamentToggle,
    )
}
