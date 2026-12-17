package com.quare.bibleplanner.core.search.presentation

import com.quare.bibleplanner.core.search.domain.model.NameMatchCorrection
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel

private const val MAX_SEARCH_SUGGESTIONS = 3

/*
 * Why: when the filters leave none of the corrected items, the screen says nothing was found instead. shownIds are
 * the items the list shows, in its order; isAllowed tells whether an item would pass the screen's own filters.
 */
fun <K : Any> buildSearchCorrection(
    correction: NameMatchCorrection<K>?,
    typedQuery: String,
    names: Map<K, String>,
    shownIds: List<K>,
    isAllowed: (K) -> Boolean,
): SearchCorrectionModel<K>? = correction?.takeIf { shownIds.isNotEmpty() }?.let { safeCorrection ->
    fun nameOf(id: K): String = names[id] ?: id.toString()
    // Why: when the filters hide the closest item, the card names the one the list does show.
    val shownId = shownIds.find { id -> id == safeCorrection.id } ?: shownIds.first()
    SearchCorrectionModel(
        shownName = nameOf(shownId),
        typedQuery = typedQuery.trim(),
        // Why: a suggestion the filters would hide would lead straight to an empty list.
        suggestions = safeCorrection.alternatives
            .filter { id -> id in names && isAllowed(id) }
            .take(MAX_SEARCH_SUGGESTIONS)
            .map { id ->
                SearchSuggestionModel(
                    id = id,
                    name = nameOf(id),
                )
            },
    )
}
