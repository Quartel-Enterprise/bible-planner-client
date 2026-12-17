package com.quare.bibleplanner.core.search.domain.model

/*
 * Why: correction is set only when nothing matched as typed, and the ids are those of the closest name instead.
 * searchedText is the query as the search compared it, so a highlight marks what the search actually matched.
 */
data class NameMatchResult<K : Any>(
    val ids: List<K>,
    val correction: NameMatchCorrection<K>?,
    val searchedText: String,
)
