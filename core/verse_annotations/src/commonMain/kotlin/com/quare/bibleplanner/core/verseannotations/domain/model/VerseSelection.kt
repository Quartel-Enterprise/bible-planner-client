package com.quare.bibleplanner.core.verseannotations.domain.model

import com.quare.bibleplanner.core.model.book.ChapterRef

/*
 * Why: a selection never spans two chapters or versions; vertical reading shows two
 * chapters, and tapping the other one starts over. With a phrase, the verses are the ones it runs through: what works
 * on whole verses (saving, notes) reads them alone, and an empty phrase means the verses themselves are selected.
 */
data class VerseSelection(
    val chapter: ChapterRef,
    val verseNumbers: List<Int>,
    val phrase: List<PhraseFragment>,
) {
    val refs: List<VerseRef>
        get() = verseNumbers.map { verseNumber ->
            VerseRef(
                chapter = chapter,
                verseNumber = verseNumber,
            )
        }

    val isPhrase: Boolean
        get() = phrase.isNotEmpty()

    // Why: null while whole verses are selected; the verses of a phrase read on as one sentence.
    val phraseQuote: String?
        get() = phrase
            .takeIf { it.isNotEmpty() }
            ?.joinToString(
                separator = " ",
                transform = PhraseFragment::quote,
            )
}
