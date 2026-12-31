package com.quare.bibleplanner.feature.books.presentation.viewmodel

import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.domain.usecase.GetBookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCoverAnimationsEnabled
import com.quare.bibleplanner.core.covers.presentation.mapper.toPresentationModel
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart

// Why: kept apart from the books' own flow, since the list must not wait for what its covers need.
internal class BooksCovers(
    private val observeCoverAnimationsEnabled: ObserveCoverAnimationsEnabled,
    private val finaleRepository: BookFinaleRepository,
    private val getBookCoverState: GetBookCoverState,
) {
    var areAnimationsEnabled: Boolean = false
        private set

    // Why: null until read, and the list has no covers meanwhile.
    private var seenCompletions: Map<BookId, Long>? = null

    // Why: emits after each change, once getCoverOrNull and areAnimationsEnabled already answer with it.
    fun observeChanges(): Flow<Unit> = combine(
        finaleRepository.observeSeenCompletions(),
        // Why: the covers show, still, while the setting loads.
        observeCoverAnimationsEnabled().onStart { emit(false) },
    ) { completions, areAnimationsOn -> completions to areAnimationsOn }
        .filter { (completions, areAnimationsOn) ->
            // Why: a change redraws the whole list.
            completions != seenCompletions || areAnimationsOn != areAnimationsEnabled
        }.map { (completions, areAnimationsOn) ->
            seenCompletions = completions
            areAnimationsEnabled = areAnimationsOn
        }

    fun getCoverOrNull(book: BookDataModel): BookCoverPresentationModel? {
        val completions = seenCompletions ?: return null
        return getBookCoverState(
            book = book,
            seenCompletedAt = completions[book.id],
        ).toPresentationModel()
    }
}
