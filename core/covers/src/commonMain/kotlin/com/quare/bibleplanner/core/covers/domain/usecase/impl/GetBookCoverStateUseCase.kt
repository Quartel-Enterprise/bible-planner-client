package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.usecase.GetBookCoverState
import com.quare.bibleplanner.core.model.book.BookDataModel

internal class GetBookCoverStateUseCase(
    private val mapper: BookCoverStateMapper,
) : GetBookCoverState {
    override fun invoke(
        book: BookDataModel,
        seenCompletedAt: Long?,
    ): BookCoverState = mapper.map(
        book = book,
        seenCompletedAt = seenCompletedAt,
    )
}
