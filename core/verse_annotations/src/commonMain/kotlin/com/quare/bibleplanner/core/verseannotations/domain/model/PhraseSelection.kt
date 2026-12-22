package com.quare.bibleplanner.core.verseannotations.domain.model

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.utils.findWholeWords

/*
 * Why: the raw points the user touched, the end exclusive; they may come in any order (dragging backwards) and fall in
 * the middle of a word, since PhraseFragment is what snaps them. The same point twice means the word under it.
 */
data class PhraseSelection(
    val chapter: ChapterRef,
    val start: VersePosition,
    val end: VersePosition,
)

// Why: public because a reader draws the words a stylus is passing over with it, before there is a phrase to store.
fun PhraseSelection.findWordsInVerse(
    verseNumber: Int,
    text: String,
): IntRange? {
    val first = minOf(start, end)
    val last = maxOf(start, end)
    if (verseNumber !in first.verseNumber..last.verseNumber) return null
    if (first == last) return text.findWordAt(first.offset)
    val words = text.findWholeWords(
        start = if (verseNumber == first.verseNumber) first.offset else 0,
        end = if (verseNumber == last.verseNumber) last.offset else text.length,
    )
    // Why: a press on the outer half of a word's edge letter is an offset at its edge, which the range leaves out.
    val startWord = if (verseNumber == start.verseNumber) text.findWordAt(start.offset) else null
    if (words == null || startWord == null) return words ?: startWord
    return minOf(words.first, startWord.first)..maxOf(words.last, startWord.last)
}

/*
 * Why: a single point has to cover the letter under it to reach its word. A press on the right half of a word's last
 * letter is reported by a text layout as the offset after it, so the letter before is the second try.
 */
private fun String.findWordAt(offset: Int): IntRange? = findWholeWords(
    start = offset,
    end = offset + 1,
) ?: findWholeWords(
    start = offset - 1,
    end = offset,
)
