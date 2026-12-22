package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ApplyPhraseHighlight

internal class ApplyPhraseHighlightUseCase(
    private val verseHighlightRangeRepository: VerseHighlightRangeRepository,
) : ApplyPhraseHighlight {
    override suspend fun invoke(
        fragments: List<PhraseFragment>,
        color: HighlightColor,
    ): PhraseHighlightEdit = PhraseHighlightEdit(
        isApplied = true,
        previousRangesByVerse = verseHighlightRangeRepository.updateColor(
            fragments = fragments,
            color = color,
        ),
    )
}
