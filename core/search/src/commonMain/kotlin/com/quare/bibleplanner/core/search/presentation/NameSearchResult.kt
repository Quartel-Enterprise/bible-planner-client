package com.quare.bibleplanner.core.search.presentation

import com.quare.bibleplanner.core.search.domain.model.NameMatchCorrection

/*
 * Why: correction is null while a tapped suggestion is pinned, since the person already chose the name. pinnedName is
 * that suggestion's name and searchedText the query as the search compared it, so a highlight marks what matched.
 */
data class NameSearchResult<K : Any>(
    val ids: Set<K>,
    val correction: NameMatchCorrection<K>?,
    val pinnedName: String?,
    val searchedText: String,
)
