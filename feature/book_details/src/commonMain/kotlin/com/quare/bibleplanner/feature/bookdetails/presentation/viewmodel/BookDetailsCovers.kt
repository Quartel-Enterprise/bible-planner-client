package com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.model.reference.toReference
import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.covers.domain.usecase.GetBookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.GetCoverPassages
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoversEnabled
import com.quare.bibleplanner.core.covers.presentation.mapper.toPresentationModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsCoverModel
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsCoverSources
import com.quare.bibleplanner.feature.bookdetails.presentation.model.CoverPassageModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart

/*
 * Why: the cover is made from the very book the page shows (createCover), rather than observed beside it. Two reads of
 * the book answer at different moments, and the finale's passage would stay a moment after a chapter was unmarked.
 */
internal class BookDetailsCovers(
    private val observeCoversEnabled: ObserveCoversEnabled,
    private val observeCoverAnimationsEnabled: ObserveCoverAnimationsEnabled,
    private val finaleRepository: BookFinaleRepository,
    private val coverRepository: CoverRepository,
    private val getBookCoverState: GetBookCoverState,
    private val getCoverPassages: GetCoverPassages,
) {
    private val noCover = BookDetailsCoverModel(
        cover = null,
        areAnimationsEnabled = false,
        passages = emptyList(),
    )

    /*
     * Why: null while the covers are off. It starts so, since the flag may wait seconds for the first fetch of the remote
     * config and the page must not.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeSources(bookId: BookId): Flow<BookDetailsCoverSources?> = observeCoversEnabled()
        .flatMapLatest { areCoversEnabled -> if (areCoversEnabled) observeEnabled(bookId) else flowOf(null) }
        .onStart { emit(null) }
        .distinctUntilChanged()

    fun createCover(
        book: BookDataModel,
        sources: BookDetailsCoverSources?,
    ): BookDetailsCoverModel {
        if (sources == null) return noCover
        val state = getBookCoverState(
            book = book,
            seenCompletedAt = sources.seenCompletedAt,
        )
        return BookDetailsCoverModel(
            cover = state.toPresentationModel(),
            areAnimationsEnabled = sources.areAnimationsEnabled,
            passages = sources.verses
                ?.let { verses ->
                    getCoverPassages(
                        book = book,
                        verses = verses,
                        seenCompletedAt = sources.seenCompletedAt,
                    )
                }.orEmpty()
                .map { passage ->
                    CoverPassageModel(
                        reference = passage.toReference(),
                        passage = passage,
                    )
                },
        )
    }

    private fun observeEnabled(bookId: BookId): Flow<BookDetailsCoverSources> = combine(
        flow = finaleRepository.observeSeenCompletions(),
        // Why: the cover shows, still and without its line, while the passages and the setting load.
        flow2 = coverRepository.observeVerses(bookId).onStart { emit(null) },
        flow3 = observeCoverAnimationsEnabled().onStart { emit(false) },
    ) { seenCompletions, verses, areAnimationsEnabled ->
        BookDetailsCoverSources(
            seenCompletedAt = seenCompletions[bookId],
            verses = verses,
            areAnimationsEnabled = areAnimationsEnabled,
        )
    }
}
