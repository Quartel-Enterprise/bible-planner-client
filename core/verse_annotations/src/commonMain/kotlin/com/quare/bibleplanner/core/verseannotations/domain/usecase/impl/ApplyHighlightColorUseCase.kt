package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ApplyHighlightColor

internal class ApplyHighlightColorUseCase(
    private val verseHighlightRepository: VerseHighlightRepository,
    private val verseHighlightRangeRepository: VerseHighlightRangeRepository,
) : ApplyHighlightColor {
    override suspend fun invoke(
        refs: List<VerseRef>,
        color: HighlightColor,
    ): Boolean {
        val currentColors = verseHighlightRepository.getColors(refs)
        val phrases = verseHighlightRangeRepository.loadPhrases(refs)
        val isAlreadyApplied = refs.isNotEmpty() && refs.all { ref ->
            val shownColor = currentColors[ref] ?: phrases[ref]?.displacedHighlight?.color
            shownColor?.key == color.key
        }
        verseHighlightRepository.setColor(
            refs = refs,
            color = color.takeUnless { isAlreadyApplied },
        )
        // Why: a new colour covers the whole verse, ranges included; clearing it leaves the ones still in the text.
        if (isAlreadyApplied) {
            verseHighlightRangeRepository.removeDisplaced(refs)
        } else {
            verseHighlightRangeRepository.removeAll(refs)
        }
        return !isAlreadyApplied
    }
}
