package com.quare.bibleplanner.core.covers.domain.usecase

import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

fun interface ObserveBookCoverStates {
    operator fun invoke(): Flow<Map<BookId, BookCoverState>>
}
