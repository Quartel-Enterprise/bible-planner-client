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
        // Why: holding on a word gives a single point, which has to cover the letter under it to reach the word.
        val endOffset = if (start == end) end.offset + 1 else end.offset
        return (start.verseNumber..end.verseNumber).mapNotNull { verseNumber ->
            val text = textByVerse[verseNumber] ?: return@mapNotNull null
            text
                .findWholeWords(
                    start = if (verseNumber == start.verseNumber) start.offset else 0,
                    end = if (verseNumber == end.verseNumber) endOffset else text.length,
                )?.let { words ->
                    PhraseFragment(
                        ref = VerseRef(
                            chapter = selection.chapter,
                            verseNumber = verseNumber,
                        ),
                        startOffset = words.first,
                        endOffset = words.last + 1,
                        quote = text.substring(words),
                    )
                }
        }
    }
}
