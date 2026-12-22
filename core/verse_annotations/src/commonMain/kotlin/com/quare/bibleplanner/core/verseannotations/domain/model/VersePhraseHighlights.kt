package com.quare.bibleplanner.core.verseannotations.domain.model

/*
 * Why: ranges never overlap and come in reading order. A range whose quote no longer matches the verse text can't be
 * placed, so its colour comes as displacedHighlight, a highlight of the whole verse, instead of being lost.
 */
data class VersePhraseHighlights(
    val ref: VerseRef,
    val ranges: List<VerseHighlightRange>,
    val displacedHighlight: VerseHighlight?,
)
