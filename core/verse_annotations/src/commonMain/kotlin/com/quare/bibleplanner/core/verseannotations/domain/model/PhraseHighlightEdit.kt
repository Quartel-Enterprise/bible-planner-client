package com.quare.bibleplanner.core.verseannotations.domain.model

/*
 * Why: carries what undoing the edit restores, only for the verses it changed, so an empty map means there is nothing
 * to undo.
 */
data class PhraseHighlightEdit(
    val isApplied: Boolean,
    val previousRangesByVerse: Map<VerseRef, List<VerseHighlightRange>>,
)
