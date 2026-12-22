package com.quare.bibleplanner.core.verseannotations.domain.model

// Why: undoing brings the previous ranges back only while the verse still has the applied ones.
data class VerseRangesChange(
    val previousRanges: List<VerseHighlightRange>,
    val appliedRanges: List<VerseHighlightRange>,
)
