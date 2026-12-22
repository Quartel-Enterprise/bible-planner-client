package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ApplyPhraseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.usecase.RemovePhraseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.usecase.TogglePhraseHighlight

internal class TogglePhraseHighlightUseCase(
    private val verseHighlightRangeRepository: VerseHighlightRangeRepository,
    private val applyPhraseHighlight: ApplyPhraseHighlight,
    private val removePhraseHighlight: RemovePhraseHighlight,
) : TogglePhraseHighlight {
    override suspend fun invoke(
        fragments: List<PhraseFragment>,
        color: HighlightColor,
    ): PhraseHighlightEdit {
        val phrases = verseHighlightRangeRepository.loadPhrases(fragments.map(PhraseFragment::ref))
        val isAlreadyApplied = fragments.isNotEmpty() && fragments.all { fragment ->
            fragment.getActiveColorOrNull(phrases[fragment.ref]?.ranges.orEmpty())?.key == color.key
        }
        return if (isAlreadyApplied) {
            removePhraseHighlight(fragments)
        } else {
            applyPhraseHighlight(
                fragments = fragments,
                color = color,
            )
        }
    }
}
