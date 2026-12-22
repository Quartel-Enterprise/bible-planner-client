package com.quare.bibleplanner.core.provider.room.dao

import com.quare.bibleplanner.core.provider.room.entity.VerseHighlightEntity
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow

internal const val HIGHLIGHT_VERSION_ID = "ACF"
internal const val HIGHLIGHT_BOOK_ID = "JHN"
internal const val HIGHLIGHT_CHAPTER = 3
internal const val HIGHLIGHT_VERSE = 16

internal fun wholeVerseHighlight(
    bibleVersionId: String = HIGHLIGHT_VERSION_ID,
    verseNumber: Int = HIGHLIGHT_VERSE,
    color: String? = "yellow",
    updatedAt: Long = 10L,
    isPendingSync: Boolean = false,
): VerseHighlightEntity = VerseHighlightEntity(
    bibleVersionId = bibleVersionId,
    bookId = HIGHLIGHT_BOOK_ID,
    chapterNumber = HIGHLIGHT_CHAPTER,
    verseNumber = verseNumber,
    startOffset = VerseHighlightEntity.WHOLE_VERSE,
    endOffset = null,
    color = color,
    quote = null,
    updatedAtEpochMillis = updatedAt,
    isPendingSync = isPendingSync,
)

internal fun highlightRange(
    bibleVersionId: String = HIGHLIGHT_VERSION_ID,
    bookId: String = HIGHLIGHT_BOOK_ID,
    chapterNumber: Int = HIGHLIGHT_CHAPTER,
    verseNumber: Int = HIGHLIGHT_VERSE,
    startOffset: Int = 0,
    endOffset: Int = startOffset + 7,
    color: String? = "yellow",
    quote: String = "For God",
    updatedAt: Long = 10L,
    isPendingSync: Boolean = false,
): VerseHighlightRangeRow = VerseHighlightRangeRow(
    bibleVersionId = bibleVersionId,
    bookId = bookId,
    chapterNumber = chapterNumber,
    verseNumber = verseNumber,
    startOffset = startOffset,
    endOffset = endOffset,
    color = color,
    quote = quote,
    updatedAtEpochMillis = updatedAt,
    isPendingSync = isPendingSync,
)
