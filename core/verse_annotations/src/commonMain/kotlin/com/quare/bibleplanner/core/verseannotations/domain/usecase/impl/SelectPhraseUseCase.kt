package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseSelectionRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SelectPhrase

internal class SelectPhraseUseCase(
    private val verseSelectionRepository: VerseSelectionRepository,
) : SelectPhrase {
    override fun invoke(phrase: List<PhraseFragment>) {
        if (phrase.isNotEmpty()) verseSelectionRepository.selectPhrase(phrase)
    }
}
