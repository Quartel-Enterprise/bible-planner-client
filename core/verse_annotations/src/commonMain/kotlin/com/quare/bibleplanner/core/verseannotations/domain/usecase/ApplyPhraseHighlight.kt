package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit

fun interface ApplyPhraseHighlight {
    // Why: always highlights, for the stylus: passing it over a phrase that already has the colour must not clear it.
    suspend operator fun invoke(
        fragments: List<PhraseFragment>,
        color: HighlightColor,
    ): PhraseHighlightEdit
}
