package com.quare.bibleplanner.feature.read.fake

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Stands in for the shared selection store. The real toggle semantics — ordering, deselecting the
 * last verse, switching chapter or version — are covered by the store's own test; this only needs to
 * behave consistently enough for the reader to react to.
 */
internal class FakeVerseSelectionStore {
    val selection: StateFlow<VerseSelection?>
        field = MutableStateFlow<VerseSelection?>(null)

    fun toggle(
        chapter: ChapterRef,
        verseNumber: Int,
    ): VerseSelection? {
        val previousNumbers = selection.value
            ?.takeIf { it.chapter == chapter && !it.isPhrase }
            ?.verseNumbers
            .orEmpty()
        val verseNumbers = if (verseNumber in previousNumbers) {
            previousNumbers - verseNumber
        } else {
            (previousNumbers + verseNumber).sorted()
        }
        selection.value = verseNumbers
            .takeIf { it.isNotEmpty() }
            ?.let {
                VerseSelection(
                    chapter = chapter,
                    verseNumbers = it,
                    phrase = emptyList(),
                )
            }
        return selection.value
    }

    fun selectVerses(
        chapter: ChapterRef,
        verseNumbers: List<Int>,
    ) {
        selection.value = VerseSelection(
            chapter = chapter,
            verseNumbers = verseNumbers.sorted(),
            phrase = emptyList(),
        )
    }

    fun selectPhrase(phrase: List<PhraseFragment>) {
        if (phrase.isEmpty()) return
        selection.value = VerseSelection(
            chapter = phrase.first().ref.chapter,
            verseNumbers = phrase.map { fragment -> fragment.ref.verseNumber },
            phrase = phrase,
        )
    }

    fun clear() {
        selection.value = null
    }
}
