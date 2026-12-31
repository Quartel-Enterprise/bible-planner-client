package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveBookCoverStates
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

internal class ObserveBookCoverStatesUseCase(
    private val booksRepository: BooksRepository,
    private val finaleRepository: BookFinaleRepository,
    private val mapper: BookCoverStateMapper,
) : ObserveBookCoverStates {
    override fun invoke(): Flow<Map<BookId, BookCoverState>> = combine(
        booksRepository.getBooksFlow(),
        finaleRepository.observeSeenCompletions(),
    ) { books, seenCompletions ->
        books.associate { book ->
            book.id to mapper.map(
                book = book,
                seenCompletedAt = seenCompletions[book.id],
            )
        }
    }.distinctUntilChanged()
}
