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
        val (start, end) = listOf(selection.start, selection.end).sorted()
        return (start.verseNumber..end.verseNumber).mapNotNull { verseNumber ->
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
