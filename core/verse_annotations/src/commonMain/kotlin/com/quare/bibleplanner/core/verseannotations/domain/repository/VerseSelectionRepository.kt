package com.quare.bibleplanner.core.verseannotations.domain.repository

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import kotlinx.coroutines.flow.StateFlow

// Why: deliberately not persisted; a selection only means something while it is on screen.
interface VerseSelectionRepository {
    val selection: StateFlow<VerseSelection?>

    fun toggle(
        chapter: ChapterRef,
        verseNumber: Int,
    ): VerseSelection?

    // Why: replaces whatever was selected; the verses are never empty.
    fun selectVerses(
        chapter: ChapterRef,
        verseNumbers: List<Int>,
    )

    // Why: replaces whatever was selected; the fragments are never empty and all belong to one chapter.
    fun selectPhrase(phrase: List<PhraseFragment>)

    fun selectWholeVerses()

    fun clear()
}
