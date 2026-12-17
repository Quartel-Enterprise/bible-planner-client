package com.quare.bibleplanner.core.search.presentation.model

// Why: tapping one of the suggestions, names as close as shownName, replaces the search text with it.
data class SearchCorrectionModel<K : Any>(
    val shownName: String,
    val typedQuery: String,
    val suggestions: List<SearchSuggestionModel<K>>,
)
