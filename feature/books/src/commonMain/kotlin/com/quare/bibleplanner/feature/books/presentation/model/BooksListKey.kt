package com.quare.bibleplanner.feature.books.presentation.model

// Why: each testament filter and layout keeps its own scroll position, so a screen holds one list state per key.
enum class BooksListKey {
    SEARCH_GRID,
    SEARCH_LIST,
    ALL_TESTAMENTS_GRID,
    ALL_TESTAMENTS_LIST,
    OLD_TESTAMENT_GRID,
    OLD_TESTAMENT_LIST,
    NEW_TESTAMENT_GRID,
    NEW_TESTAMENT_LIST,
}
