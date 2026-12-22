package com.quare.bibleplanner.core.verseannotations.domain.model

/*
 * Why: carries what undoing the edit restores, only for the verses it changed, so an empty map means there is nothing
 * to undo. The map, not isApplied, says whether the edit changed anything: isApplied is which way it went, true for a
 * phrase that already had the colour too.
 */
data class PhraseHighlightEdit(
    val isApplied: Boolean,
    val previousRangesByVerse: Map<VerseRef, List<VerseHighlightRange>>,
)
