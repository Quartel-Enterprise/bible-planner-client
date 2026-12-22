package com.quare.bibleplanner.core.provider.room.relation

/*
 * Why: a verse_highlights row that holds a range, where the offsets and the quote are never null. The offsets are
 * UTF-16 code units into the verse text of that version, endOffset exclusive; the quote tells whether it changed since.
 */
data class VerseHighlightRangeRow(
    val bibleVersionId: String,
    val bookId: String,
    val chapterNumber: Int,
    val verseNumber: Int,
    val startOffset: Int,
    val endOffset: Int,
    val color: String?,
    val quote: String,
    val updatedAtEpochMillis: Long,
    val isPendingSync: Boolean,
)
