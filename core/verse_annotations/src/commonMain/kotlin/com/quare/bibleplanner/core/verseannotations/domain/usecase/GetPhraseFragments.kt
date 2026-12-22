package com.quare.bibleplanner.core.verseannotations.domain.usecase

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection

fun interface GetPhraseFragments {
    // Why: empty when the selection reaches no word, such as a press on the space between two.
    suspend operator fun invoke(selection: PhraseSelection): List<PhraseFragment>
}
