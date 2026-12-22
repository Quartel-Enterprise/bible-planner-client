package com.quare.bibleplanner.core.verseannotations.domain.usecase.impl

import com.quare.bibleplanner.core.verseannotations.domain.factory.PhraseFragmentFactory
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection
import com.quare.bibleplanner.core.verseannotations.domain.repository.VerseHighlightRangeRepository
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetPhraseFragments

internal class GetPhraseFragmentsUseCase(
    private val verseHighlightRangeRepository: VerseHighlightRangeRepository,
    private val phraseFragmentFactory: PhraseFragmentFactory,
) : GetPhraseFragments {
    override suspend fun invoke(selection: PhraseSelection): List<PhraseFragment> {
        val verseNumbers = listOf(selection.start.verseNumber, selection.end.verseNumber)
        return phraseFragmentFactory.create(
            selection = selection,
            textByVerse = verseHighlightRangeRepository.loadVerseTexts(
                chapter = selection.chapter,
                verseNumbers = verseNumbers.min()..verseNumbers.max(),
            ),
        )
    }
}
