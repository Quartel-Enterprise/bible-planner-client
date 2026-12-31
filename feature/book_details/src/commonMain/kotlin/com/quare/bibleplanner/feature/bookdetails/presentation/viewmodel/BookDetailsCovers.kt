package com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.model.reference.toReference
import com.quare.bibleplanner.core.covers.domain.finale.BookFinales
import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.covers.domain.usecase.GetBookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.GetCoverPassages
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.core.covers.presentation.mapper.toPresentationModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsCoverModel
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsCoverSources
import com.quare.bibleplanner.feature.bookdetails.presentation.model.CoverPassageModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/*
 * Why: the cover is made from the very book the page shows (createCover), rather than observed beside it. Two reads of
 * the book answer at different moments, and the finale's passage would stay a moment after a chapter was unmarked.
 */
internal class BookDetailsCovers(
    private val observeCoverAnimationsEnabled: ObserveCoverAnimationsEnabled,
    private val finaleRepository: BookFinaleRepository,
    private val coverRepository: CoverRepository,
    private val getBookCoverState: GetBookCoverState,
    private val getCoverPassages: GetCoverPassages,
    private val bookFinales: BookFinales,
) {
    private val noCover = BookDetailsCoverModel(
        cover = null,
        finale = null,
        areAnimationsEnabled = false,
        passages = emptyList(),
    )

    // Why: it starts null, so the page shows before the covers' sources answer.
    fun observeSources(page: BookDetailsNavRoute): Flow<BookDetailsCoverSources?> = observeLoaded(page)
        .map<BookDetailsCoverSources, BookDetailsCoverSources?> { it }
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
            finale = state.finale,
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

    private fun observeLoaded(page: BookDetailsNavRoute): Flow<BookDetailsCoverSources> = combine(
        flow = finaleRepository.observeSeenCompletions(),
        // Why: the cover shows, still and without its line, while the passages and the setting load.
        flow2 = coverRepository.observeVerses(BookId.valueOf(page.bookId)).onStart { emit(null) },
        flow3 = observeCoverAnimationsEnabled().map<Boolean, Boolean?> { it }.onStart { emit(null) },
        flow4 = bookFinales.observeCanPlayOn(page),
    ) { seenCompletions, verses, areAnimationsEnabled, canPlayFinale ->
        BookDetailsCoverSources(
            seenCompletedAt = seenCompletions[BookId.valueOf(page.bookId)],
            verses = verses,
            areAnimationsEnabled = areAnimationsEnabled == true,
            // Why: a finale started before the setting answers would end at once, as with the animations off.
            canPlayFinale = canPlayFinale && areAnimationsEnabled != null,
        )
    }
}
