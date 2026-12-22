package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.UndoPhraseHighlight

internal class UndoPhraseHighlightUseCase(
    private val verseHighlightRangeRepository: VerseHighlightRangeRepository,
) : UndoPhraseHighlight {
    override suspend fun invoke(edit: PhraseHighlightEdit) {
        verseHighlightRangeRepository.restore(edit.previousRangesByVerse)
    }
}
