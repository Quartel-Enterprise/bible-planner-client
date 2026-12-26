package com.quare.bibleplanner.windows.bridge.screen.search

import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel

internal fun <K : Any> SearchCorrectionModel<K>.toState(getId: (K) -> String): SearchCorrectionState =
    SearchCorrectionState(
        shownName = shownName,
        typedQuery = typedQuery,
        suggestions = suggestions.map { suggestion ->
            SearchSuggestionState(
                id = getId(suggestion.id),
                name = suggestion.name,
            )
        },
    )
