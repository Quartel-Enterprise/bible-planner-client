package com.quare.bibleplanner.core.verseannotations.domain.model

// Why: the part of a selected phrase inside one verse, in whole words; a phrase that crosses verses has one per verse.
data class PhraseFragment(
    val ref: VerseRef,
    val startOffset: Int,
    val endOffset: Int,
    val quote: String,
) {
    fun getActiveColorOrNull(ranges: List<VerseHighlightRange>): HighlightColor? = ranges
        .find { range -> range.ref == ref && range.startOffset <= startOffset && range.endOffset >= endOffset }
        ?.color
}
