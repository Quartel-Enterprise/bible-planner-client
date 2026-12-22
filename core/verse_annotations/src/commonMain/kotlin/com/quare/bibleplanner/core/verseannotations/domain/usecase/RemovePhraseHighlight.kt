package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit

fun interface RemovePhraseHighlight {
    suspend operator fun invoke(fragments: List<PhraseFragment>): PhraseHighlightEdit
}
