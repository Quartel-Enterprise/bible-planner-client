package com.quare.bibleplanner.feature.read.fake

import com.quare.bibleplanner.core.utils.findWholeWords
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetPhraseFragments

/**
 * Snaps the selection to whole words as the real use case, which is internal to its module, promises to: the points may
 * come in any order, the end is exclusive, and the same point twice is the word under it.
 */
internal object SnappingGetPhraseFragments : GetPhraseFragments {
    override fun invoke(
        selection: PhraseSelection,
        textByVerse: Map<Int, String>,
    ): List<PhraseFragment> {
        val (first, last) = listOf(selection.start, selection.end)
            .sortedWith(compareBy(VersePosition::verseNumber, VersePosition::offset))
        val end = if (first == last) last.copy(offset = last.offset + 1) else last
        return textByVerse
            .filterKeys { verseNumber -> verseNumber in first.verseNumber..end.verseNumber }
            .toList()
            .sortedBy { (verseNumber, _) -> verseNumber }
            .mapNotNull { (verseNumber, text) ->
                text
                    .findWholeWords(
                        start = if (verseNumber == first.verseNumber) first.offset else 0,
                        end = if (verseNumber == end.verseNumber) end.offset else text.length,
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
