package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseHighlightEdit

fun interface UndoPhraseHighlight {
    suspend operator fun invoke(edit: PhraseHighlightEdit)
}
