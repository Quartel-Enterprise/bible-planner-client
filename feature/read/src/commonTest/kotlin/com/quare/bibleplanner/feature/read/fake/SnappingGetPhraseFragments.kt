package com.quare.bibleplanner.feature.read.fake

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.model.findWordsInVerse
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetPhraseFragments

/**
 * Snaps the selection to whole words with the rule of the real use case, which is internal to its module.
 */
internal object SnappingGetPhraseFragments : GetPhraseFragments {
    override fun invoke(
        selection: PhraseSelection,
        textByVerse: Map<Int, String>,
    ): List<PhraseFragment> = textByVerse
        .toList()
        .sortedBy { (verseNumber, _) -> verseNumber }
        .mapNotNull { (verseNumber, text) ->
            selection
                .findWordsInVerse(
                    verseNumber = verseNumber,
                    text = text,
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
