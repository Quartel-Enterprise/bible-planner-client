package com.quare.bibleplanner.core.verseannotations.domain.factory

import com.quare.bibleplanner.core.utils.findWholeWords
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef

internal class PhraseFragmentFactory {
    fun create(
        selection: PhraseSelection,
        textByVerse: Map<Int, String>,
    ): List<PhraseFragment> {
        val (start, end) = listOf(selection.start, selection.end)
            .sortedWith(compareBy(VersePosition::verseNumber, VersePosition::offset))
        if (start == end) {
            return listOfNotNull(
                createWordOrNull(
                    selection = selection,
                    textByVerse = textByVerse,
                ),
            )
        }
        return (start.verseNumber..end.verseNumber).mapNotNull { verseNumber ->
            val text = textByVerse[verseNumber] ?: return@mapNotNull null
            text
                .findWholeWords(
                    start = if (verseNumber == start.verseNumber) start.offset else 0,
                    end = if (verseNumber == end.verseNumber) end.offset else text.length,
                )?.let { words ->
                    createFragment(
                        selection = selection,
                        verseNumber = verseNumber,
                        text = text,
                        words = words,
                    )
                }
        }
    }

    /*
     * Why: a single point has to cover the letter under it to reach its word. A press on the right half of a word's
     * last letter is reported by a text layout as the offset after it, so the letter before is the second try.
     */
    private fun createWordOrNull(
        selection: PhraseSelection,
        textByVerse: Map<Int, String>,
    ): PhraseFragment? {
        val (verseNumber, offset) = selection.start
        val text = textByVerse[verseNumber] ?: return null
        val word = text.findWholeWords(
            start = offset,
            end = offset + 1,
        ) ?: text.findWholeWords(
            start = offset - 1,
            end = offset,
        )
        return word?.let { words ->
            createFragment(
                selection = selection,
                verseNumber = verseNumber,
                text = text,
                words = words,
            )
        }
    }

    private fun createFragment(
        selection: PhraseSelection,
        verseNumber: Int,
        text: String,
        words: IntRange,
    ): PhraseFragment = PhraseFragment(
        ref = VerseRef(
            chapter = selection.chapter,
            verseNumber = verseNumber,
        ),
        startOffset = words.first,
        endOffset = words.last + 1,
        quote = text.substring(words),
    )
}
