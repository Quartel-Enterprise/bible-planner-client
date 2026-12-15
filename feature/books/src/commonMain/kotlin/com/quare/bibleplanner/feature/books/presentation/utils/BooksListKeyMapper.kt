package com.quare.bibleplanner.feature.books.presentation.utils

import com.quare.bibleplanner.feature.books.presentation.model.BookTestamentFilter
import com.quare.bibleplanner.feature.books.presentation.model.BooksListKey
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState

fun BooksUiState.toListKey(): BooksListKey {
    if (this !is BooksUiState.Success) return BooksListKey.SEARCH_GRID
    val isGrid = layoutFormat.isGrid
    if (!shouldShowTestamentToggle) {
        return isGrid.pick(
            grid = BooksListKey.SEARCH_GRID,
            list = BooksListKey.SEARCH_LIST,
        )
    }
    return when (selectedTestamentFilter) {
        BookTestamentFilter.All -> isGrid.pick(
            grid = BooksListKey.ALL_TESTAMENTS_GRID,
            list = BooksListKey.ALL_TESTAMENTS_LIST,
        )

        BookTestamentFilter.OldTestament -> isGrid.pick(
            grid = BooksListKey.OLD_TESTAMENT_GRID,
            list = BooksListKey.OLD_TESTAMENT_LIST,
        )

        BookTestamentFilter.NewTestament -> isGrid.pick(
            grid = BooksListKey.NEW_TESTAMENT_GRID,
            list = BooksListKey.NEW_TESTAMENT_LIST,
        )
    }
}

private fun Boolean.pick(
    grid: BooksListKey,
    list: BooksListKey,
): BooksListKey = if (this) grid else list
