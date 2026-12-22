package com.quare.bibleplanner.core.verseannotations.domain.model

// Why: offsets are UTF-16 code units into the verse text of its version, startOffset inclusive, endOffset exclusive.
data class VerseHighlightRange(
    val ref: VerseRef,
    val startOffset: Int,
    val endOffset: Int,
    val color: HighlightColor,
    val quote: String,
    val updatedAtEpochMillis: Long,
)
