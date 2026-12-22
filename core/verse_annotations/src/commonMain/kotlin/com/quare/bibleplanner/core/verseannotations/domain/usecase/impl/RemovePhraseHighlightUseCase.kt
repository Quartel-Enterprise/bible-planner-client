package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.RemovePhraseHighlight

internal class RemovePhraseHighlightUseCase(
    private val verseHighlightRangeRepository: VerseHighlightRangeRepository,
) : RemovePhraseHighlight {
    override suspend fun invoke(fragments: List<PhraseFragment>): PhraseHighlightEdit = PhraseHighlightEdit(
        isApplied = false,
        previousRangesByVerse = verseHighlightRangeRepository.updateColor(
            fragments = fragments,
            color = null,
        ),
    )
}
