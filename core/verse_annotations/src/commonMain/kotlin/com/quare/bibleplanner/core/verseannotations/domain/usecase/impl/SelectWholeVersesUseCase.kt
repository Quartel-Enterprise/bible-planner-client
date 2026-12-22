package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseSelectionRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SelectWholeVerses

internal class SelectWholeVersesUseCase(
    private val verseSelectionRepository: VerseSelectionRepository,
) : SelectWholeVerses {
    override fun invoke() {
        verseSelectionRepository.selectWholeVerses()
    }
}
