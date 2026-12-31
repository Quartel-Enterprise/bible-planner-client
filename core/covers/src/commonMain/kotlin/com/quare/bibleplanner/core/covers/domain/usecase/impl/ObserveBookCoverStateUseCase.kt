package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveBookCoverState
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

internal class ObserveBookCoverStateUseCase(
    private val booksRepository: BooksRepository,
    private val finaleRepository: BookFinaleRepository,
    private val mapper: BookCoverStateMapper,
) : ObserveBookCoverState {
    override fun invoke(bookId: BookId): Flow<BookCoverState?> = combine(
        booksRepository.getBookByIdFlow(bookId),
        finaleRepository.observeSeenCompletions(),
    ) { book, seenCompletions ->
        book?.let {
            mapper.map(
                book = it,
                seenCompletedAt = seenCompletions[bookId],
            )
        }
    }.distinctUntilChanged()
}
