package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit

fun interface TogglePhraseHighlight {
    // Why: for the palette, where tapping the colour the whole phrase already has removes it, as ApplyHighlightColor does.
    suspend operator fun invoke(
        fragments: List<PhraseFragment>,
        color: HighlightColor,
    ): PhraseHighlightEdit
}
