package com.quare.bibleplanner.core.covers.domain.usecase.impl

import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.model.book.BookDataModel

internal class BookCoverStateMapper {
    fun map(
        book: BookDataModel,
        seenCompletedAt: Long?,
    ): BookCoverState {
        val completedAt = book.getCompletedAtOrNull()
        return BookCoverState(
            bookId = book.id,
            readShare = if (book.chapters.isEmpty()) {
                0f
            } else {
                book.chapters.count { it.isRead }.toFloat() / book.chapters.size
            },
            finale = when {
                completedAt == null -> BookFinaleState.NOT_FINISHED
                seenCompletedAt == null || seenCompletedAt < completedAt -> BookFinaleState.WAITING_TO_BE_SEEN
                else -> BookFinaleState.SEEN
            },
        )
    }
}
