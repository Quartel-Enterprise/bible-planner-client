package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseSelectionRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SelectVerses

internal class SelectVersesUseCase(
    private val verseSelectionRepository: VerseSelectionRepository,
) : SelectVerses {
    override fun invoke(
        chapter: ChapterRef,
        verseNumbers: List<Int>,
    ) {
        verseSelectionRepository.selectVerses(
            chapter = chapter,
            verseNumbers = verseNumbers,
        )
    }
}
