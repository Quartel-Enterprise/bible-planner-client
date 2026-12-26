package com.quare.bibleplanner.windows.bridge.screen.search

import kotlinx.serialization.Serializable

// Why: set when nothing matched the search as typed: what is shown is the ones of shownName.
@Serializable
internal data class SearchCorrectionState(
    val shownName: String,
    val typedQuery: String,
    val suggestions: List<SearchSuggestionState>,
)
