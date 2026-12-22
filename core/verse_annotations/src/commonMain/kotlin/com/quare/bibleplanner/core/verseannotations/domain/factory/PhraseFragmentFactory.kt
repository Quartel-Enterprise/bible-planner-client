package com.quare.bibleplanner.core.verseannotations.domain.factory

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.model.findWordsInVerse

internal class PhraseFragmentFactory {
    fun create(
        selection: PhraseSelection,
        textByVerse: Map<Int, String>,
    ): List<PhraseFragment> {
        val first = minOf(selection.start, selection.end)
        val last = maxOf(selection.start, selection.end)
        return (first.verseNumber..last.verseNumber).mapNotNull { verseNumber ->
            val text = textByVerse[verseNumber] ?: return@mapNotNull null
            selection
                .findWordsInVerse(
                    verseNumber = verseNumber,
                    text = text,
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
