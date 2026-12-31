package com.quare.bibleplanner.feature.bookdetails.presentation.viewmodel

import com.quare.bibleplanner.core.books.domain.model.reference.ScripturePassage
import com.quare.bibleplanner.core.books.domain.model.reference.toReference
import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveBookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverPassages
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoversEnabled
import com.quare.bibleplanner.core.covers.presentation.mapper.toPresentationModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsCoverModel
import com.quare.bibleplanner.feature.bookdetails.presentation.model.CoverPassageModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onStart

internal class BookDetailsCovers(
    private val observeCoversEnabled: ObserveCoversEnabled,
    private val observeBookCoverState: ObserveBookCoverState,
    private val observeCoverAnimationsEnabled: ObserveCoverAnimationsEnabled,
    private val observeCoverPassages: ObserveCoverPassages,
) {
    private val noCover = BookDetailsCoverModel(
        cover = null,
        areAnimationsEnabled = false,
        passages = emptyList(),
    )

    /*
     * Why: starts with no cover, as with the flag off, since the flag may wait seconds for the first fetch of the remote
     * config and the page must not.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(bookId: BookId): Flow<BookDetailsCoverModel> = observeCoversEnabled()
        .flatMapLatest { areCoversEnabled ->
            if (areCoversEnabled) {
                combine(
                    observeBookCoverState(bookId),
                    // Why: the cover shows, still and without its line, while the setting and the passages load.
                    observeCoverAnimationsEnabled().onStart { emit(false) },
                    observeCoverPassages(bookId).onStart { emit(emptyList()) },
                    ::createCover,
                )
            } else {
                flowOf(noCover)
            }
        }.onStart { emit(noCover) }
        .distinctUntilChanged()

    private fun createCover(
        state: BookCoverState?,
        areAnimationsEnabled: Boolean,
        passages: List<ScripturePassage>,
    ): BookDetailsCoverModel = BookDetailsCoverModel(
        cover = state?.toPresentationModel(),
        areAnimationsEnabled = areAnimationsEnabled,
        passages = passages.map { passage ->
            CoverPassageModel(
                reference = passage.toReference(),
                passage = passage,
            )
        },
    )
}
