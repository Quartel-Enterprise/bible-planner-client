package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment

fun interface SelectPhrase {
    // Why: a phrase that reaches no word selects nothing, and what was selected stays.
    operator fun invoke(phrase: List<PhraseFragment>)
}
