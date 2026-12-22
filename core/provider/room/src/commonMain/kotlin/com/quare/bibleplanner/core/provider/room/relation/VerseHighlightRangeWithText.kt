package com.quare.bibleplanner.core.provider.room.relation

import androidx.room3.Embedded

// Why: the verse text tells whether the range's quote still matches it; it is null while the version isn't downloaded.
data class VerseHighlightRangeWithText(
    @Embedded
    val range: VerseHighlightRangeRow,
    val verseText: String?,
)
