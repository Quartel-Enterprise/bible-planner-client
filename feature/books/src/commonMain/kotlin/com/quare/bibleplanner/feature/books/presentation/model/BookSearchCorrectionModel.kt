package com.quare.bibleplanner.feature.books.presentation.model

// Why: tapping one of the suggestions, names as close as shownName, replaces the search text with it.
data class BookSearchCorrectionModel(
    val shownName: String,
    val typedQuery: String,
    val suggestions: List<BookSearchSuggestionModel>,
)
