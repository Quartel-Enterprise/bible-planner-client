package com.quare.bibleplanner.core.covers.domain.usecase

import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

// Why: null for a book that isn't stored yet.
fun interface ObserveBookCoverState {
    operator fun invoke(bookId: BookId): Flow<BookCoverState?>
}
