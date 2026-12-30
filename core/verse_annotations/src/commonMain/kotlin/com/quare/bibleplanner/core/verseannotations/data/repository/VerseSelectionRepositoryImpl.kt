package com.quare.bibleplanner.core.verseannotations.data.repository

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseSelectionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

internal class VerseSelectionRepositoryImpl : VerseSelectionRepository {
    override val selection: StateFlow<VerseSelection?>
        field = MutableStateFlow<VerseSelection?>(null)

    override fun toggle(
        chapter: ChapterRef,
        verseNumber: Int,
    ): VerseSelection? {
        selection.update { current ->
            // Why: a verse picked while a phrase is open starts a selection of whole verses with that verse alone.
            val previousNumbers = current
                ?.takeIf { it.chapter == chapter && !it.isPhrase }
                ?.verseNumbers
                .orEmpty()
            val verseNumbers = if (verseNumber in previousNumbers) {
                previousNumbers - verseNumber
            } else {
                (previousNumbers + verseNumber).sorted()
            }
            if (verseNumbers.isEmpty()) {
                null
            } else {
                VerseSelection(
                    chapter = chapter,
                    verseNumbers = verseNumbers,
                    phrase = emptyList(),
                )
            }
        }
        return selection.value
    }

    override fun selectVerses(
        chapter: ChapterRef,
        verseNumbers: List<Int>,
    ) {
        selection.update {
            VerseSelection(
                chapter = chapter,
                verseNumbers = verseNumbers.sorted(),
                phrase = emptyList(),
            )
        }
    }

    override fun selectPhrase(phrase: List<PhraseFragment>) {
        selection.update {
            VerseSelection(
                chapter = phrase.first().ref.chapter,
                verseNumbers = phrase.map { fragment -> fragment.ref.verseNumber },
                phrase = phrase,
            )
        }
    }

    override fun selectWholeVerses() {
        selection.update { current -> current?.copy(phrase = emptyList()) }
    }

    override fun clear() {
        selection.update { null }
    }
}
