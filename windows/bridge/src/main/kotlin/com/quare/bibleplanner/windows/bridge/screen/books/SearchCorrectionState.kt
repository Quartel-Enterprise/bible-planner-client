package com.quare.bibleplanner.windows.bridge.screen.books

import kotlinx.serialization.Serializable

// Why: set when nothing matched the search as typed: the books shown are those of shownName.
@Serializable
internal data class SearchCorrectionState(
    val shownName: String,
    val typedQuery: String,
    val suggestions: List<SearchSuggestionState>,
)
