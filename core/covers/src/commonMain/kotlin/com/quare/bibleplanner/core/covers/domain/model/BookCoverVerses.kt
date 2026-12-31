package com.quare.bibleplanner.core.covers.domain.model

// Why: the finale's verses give the finale away, so they are kept apart from the scene's until it was seen.
data class BookCoverVerses(
    val scene: List<CoverVerses>,
    val finale: List<CoverVerses>,
)
