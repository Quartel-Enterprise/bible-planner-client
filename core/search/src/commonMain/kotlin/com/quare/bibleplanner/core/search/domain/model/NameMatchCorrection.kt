package com.quare.bibleplanner.core.search.domain.model

// Why: alternatives are the names just as close as id's, which the person may have meant instead.
data class NameMatchCorrection<K : Any>(
    val id: K,
    val alternatives: List<K>,
)
