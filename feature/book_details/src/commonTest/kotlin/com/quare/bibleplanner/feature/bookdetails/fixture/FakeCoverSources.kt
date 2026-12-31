package com.quare.bibleplanner.feature.bookdetails.fixture

import com.quare.bibleplanner.core.covers.di.coversModule
import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.covers.testing.FakeBookFinaleRepository
import com.quare.bibleplanner.core.covers.testing.FakeCoverRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel.BookDetailsCovers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import org.koin.dsl.koinApplication

/*
 * What core/covers answers, for a test to set. A null flag or animations setting hasn't answered yet. The rules that make
 * a cover of a book are the real ones: they read nothing, and a stand-in could follow others.
 */
internal class FakeCoverSources(
    areCoversEnabled: Boolean?,
    areAnimationsEnabled: Boolean?,
    seenCompletions: Map<BookId, Long>,
    verses: BookCoverVerses?,
) {
    val coversEnabled = MutableStateFlow(areCoversEnabled)
    val animationsEnabled = MutableStateFlow(areAnimationsEnabled)
    private val finaleRepository = FakeBookFinaleRepository().also { it.seenCompletions.value = seenCompletions }
    private val coverRepository = FakeCoverRepository().also { it.verses.value = verses }
    private val koin = koinApplication { modules(coversModule) }.koin

    fun setFinaleSeen(bookId: BookId) {
        finaleRepository.seenCompletions.value = mapOf(bookId to COMPLETED_AT)
    }

    fun createCovers(): BookDetailsCovers = BookDetailsCovers(
        observeCoversEnabled = { coversEnabled.filterNotNull() },
        observeCoverAnimationsEnabled = { animationsEnabled.filterNotNull() },
        finaleRepository = finaleRepository,
        coverRepository = coverRepository,
        getBookCoverState = koin.get(),
        getCoverPassages = koin.get(),
    )
}
