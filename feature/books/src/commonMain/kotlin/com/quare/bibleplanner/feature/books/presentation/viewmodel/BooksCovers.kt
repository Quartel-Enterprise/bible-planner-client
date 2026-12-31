package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.domain.usecase.GetBookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoversEnabled
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.books.presentation.model.BookCoverPresentationModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

/*
 * Why: kept apart from the books' own flow, since the flag may wait seconds for the first fetch of the remote config and
 * the list must not. Until it answers, the list has no covers, as with the flag off.
 */
internal class BooksCovers(
    private val observeCoversEnabled: ObserveCoversEnabled,
    private val observeCoverAnimationsEnabled: ObserveCoverAnimationsEnabled,
    private val finaleRepository: BookFinaleRepository,
    private val getBookCoverState: GetBookCoverState,
) {
    var areAnimationsEnabled: Boolean = false
        private set

    // Why: null while the covers are off.
    private var seenCompletions: Map<BookId, Long>? = null

    // Why: emits after each change, once getCoverOrNull and areAnimationsEnabled already answer with it.
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeChanges(): Flow<Unit> = observeCoversEnabled()
        .flatMapLatest { areCoversEnabled ->
            if (areCoversEnabled) {
                combine(
                    finaleRepository.observeSeenCompletions(),
                    // Why: the covers show, still, while the setting loads.
                    observeCoverAnimationsEnabled().onStart { emit(false) },
                ) { completions, areAnimationsOn -> completions to areAnimationsOn }
            } else {
                flowOf(null to false)
            }
        }.filter { (completions, areAnimationsOn) ->
            // Why: the flag's answer is usually the off this starts with, and a change redraws the whole list.
            completions != seenCompletions || areAnimationsOn != areAnimationsEnabled
        }.map { (completions, areAnimationsOn) ->
            seenCompletions = completions
            areAnimationsEnabled = areAnimationsOn
        }

    fun getCoverOrNull(book: BookDataModel): BookCoverPresentationModel? {
        val completions = seenCompletions ?: return null
        val state = getBookCoverState(
            book = book,
            seenCompletedAt = completions[book.id],
        )
        return BookCoverPresentationModel(
            readShare = state.readShare,
            isCheckVisible = state.finale != BookFinaleState.NOT_FINISHED,
            isFinaleVisible = state.finale == BookFinaleState.SEEN,
        )
    }
}
