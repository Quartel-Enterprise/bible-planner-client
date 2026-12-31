package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.repository.BooksRepository
import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.covers.domain.usecase.MarkBookFinaleSeen
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.first

internal class MarkBookFinaleSeenUseCase(
    private val booksRepository: BooksRepository,
    private val finaleRepository: BookFinaleRepository,
) : MarkBookFinaleSeen {
    override suspend fun invoke(bookId: BookId) {
        val completedAt = booksRepository.getBookByIdFlow(bookId).first()?.getCompletedAtOrNull() ?: return
        finaleRepository.markSeen(
            bookId = bookId,
            completedAt = completedAt,
        )
    }
}
