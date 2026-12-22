package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.verseannotations.domain.factory.PhraseFragmentFactory
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetPhraseFragments

internal class GetPhraseFragmentsUseCase(
    private val phraseFragmentFactory: PhraseFragmentFactory,
) : GetPhraseFragments {
    override fun invoke(
        selection: PhraseSelection,
        textByVerse: Map<Int, String>,
    ): List<PhraseFragment> = phraseFragmentFactory.create(
        selection = selection,
        textByVerse = textByVerse,
    )
}
