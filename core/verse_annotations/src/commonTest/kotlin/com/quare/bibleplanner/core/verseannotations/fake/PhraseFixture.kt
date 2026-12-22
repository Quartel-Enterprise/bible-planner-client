package com.quare.bibleplanner.core.verseannotations.fake

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.room.relation.VerseHighlightRangeRow
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef

/*
 * Builds the ranges, fragments and rows of a verse from the words they cover, so a test reads as the phrase it marks:
 * the offsets are where the quote is found in the text.
 */
internal object PhraseFixture {
    const val TEXT = "No princípio, Deus criou os céus e a terra."
    const val OLD_TIMESTAMP = 100L

    val chapter = ChapterRef(
        bibleVersionId = "ACF",
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
    val yellow: HighlightColor = HighlightColor.Preset(PresetHighlightColor.YELLOW)
    val green: HighlightColor = HighlightColor.Preset(PresetHighlightColor.GREEN)
    val pink: HighlightColor = HighlightColor.Preset(PresetHighlightColor.PINK)

    fun verseRef(verseNumber: Int): VerseRef = VerseRef(
        chapter = chapter,
        verseNumber = verseNumber,
    )

    fun range(
        quote: String,
        color: HighlightColor = yellow,
        verseNumber: Int = 1,
        updatedAt: Long = OLD_TIMESTAMP,
        text: String = TEXT,
    ): VerseHighlightRange {
        val startOffset = text.indexOf(quote)
        return VerseHighlightRange(
            ref = verseRef(verseNumber),
            startOffset = startOffset,
            endOffset = startOffset + quote.length,
            color = color,
            quote = quote,
            updatedAtEpochMillis = updatedAt,
        )
    }

    fun fragment(
        quote: String,
        verseNumber: Int = 1,
        text: String = TEXT,
    ): PhraseFragment {
        val startOffset = text.indexOf(quote)
        return PhraseFragment(
            ref = verseRef(verseNumber),
            startOffset = startOffset,
            endOffset = startOffset + quote.length,
            quote = quote,
        )
    }

    fun row(
        quote: String,
        color: String? = yellow.key,
        verseNumber: Int = 1,
        updatedAt: Long = OLD_TIMESTAMP,
        isPendingSync: Boolean = false,
        text: String = TEXT,
        chapterRef: ChapterRef = chapter,
    ): VerseHighlightRangeRow {
        val startOffset = text.indexOf(quote)
        return VerseHighlightRangeRow(
            bibleVersionId = chapterRef.bibleVersionId,
            bookId = chapterRef.bookId.name,
            chapterNumber = chapterRef.chapterNumber,
            verseNumber = verseNumber,
            startOffset = startOffset,
            endOffset = startOffset + quote.length,
            color = color,
            quote = quote,
            updatedAtEpochMillis = updatedAt,
            isPendingSync = isPendingSync,
        )
    }

    fun verseHighlight(
        color: HighlightColor,
        verseNumber: Int = 1,
        updatedAt: Long = OLD_TIMESTAMP,
    ): VerseHighlight = VerseHighlight(
        ref = verseRef(verseNumber),
        color = color,
        updatedAtEpochMillis = updatedAt,
    )
}
