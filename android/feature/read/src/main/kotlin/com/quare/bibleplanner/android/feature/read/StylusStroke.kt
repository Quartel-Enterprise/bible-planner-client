package com.quare.bibleplanner.android.feature.read

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.utils.findWholeWords
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition

// Why: the start is where the stylus went down, so in a stroke backwards it comes after the end.
internal data class StylusStroke(
    val chapter: ChapterRef,
    val start: VersePosition,
    val end: VersePosition,
)

/*
 * Why: the mark drawn under the stylus takes the words the highlight will take once it lifts, a single point included:
 * on the right half of a word's last letter the layout answers with the offset after it.
 */
internal fun StylusStroke.getMarkedWords(
    verseNumber: Int,
    text: String,
): IntRange? {
    val first = minOf(start, end)
    val last = maxOf(start, end)
    if (verseNumber !in first.verseNumber..last.verseNumber) return null
    if (first == last) {
        return text.findWholeWords(
            start = first.offset,
            end = first.offset + 1,
        ) ?: text.findWholeWords(
            start = first.offset - 1,
            end = first.offset,
        )
    }
    return text.findWholeWords(
        start = if (verseNumber == first.verseNumber) first.offset else 0,
        end = if (verseNumber == last.verseNumber) last.offset else text.length,
    )
}
