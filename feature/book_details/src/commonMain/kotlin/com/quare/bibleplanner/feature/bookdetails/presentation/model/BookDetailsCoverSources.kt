package com.quare.bibleplanner.feature.bookdetails.presentation.model

import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses

// Why: seenCompletedAt is null while the finale was never seen, and verses while the covers weren't downloaded.
internal data class BookDetailsCoverSources(
    val seenCompletedAt: Long?,
    val verses: BookCoverVerses?,
    val areAnimationsEnabled: Boolean,
    val canPlayFinale: Boolean,
)
