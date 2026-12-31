package com.quare.bibleplanner.core.covers.domain.usecase

import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.model.book.BookDataModel

/*
 * Why: for a screen that already observes the books: ObserveBookCoverStates reads all of them, with every verse, once
 * more. seenCompletedAt is the book's in BookFinaleRepository.observeSeenCompletions().
 */
fun interface GetBookCoverState {
    operator fun invoke(
        book: BookDataModel,
        seenCompletedAt: Long?,
    ): BookCoverState
}
