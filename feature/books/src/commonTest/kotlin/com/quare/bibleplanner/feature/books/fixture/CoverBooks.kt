package com.quare.bibleplanner.feature.books.fixture

import com.quare.bibleplanner.core.covers.domain.model.BookCoverState
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleState
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookDataModel
import com.quare.bibleplanner.core.model.book.BookId

// Each entry is when a chapter was read, or null for one still unread.
internal fun coverBook(
    id: BookId,
    chaptersReadAt: List<Long?>,
    isFavorite: Boolean = false,
): BookDataModel = BookDataModel(
    id = id,
    chapters = chaptersReadAt.mapIndexed { index, readAt ->
        BookChapterModel(
            number = index + 1,
            verses = emptyList(),
            isRead = readAt != null,
            readUpdatedAt = readAt,
        )
    },
    isRead = chaptersReadAt.isNotEmpty() && null !in chaptersReadAt,
    isFavorite = isFavorite,
)

// A stand-in for the real mapping, which core/covers has and tests.
internal fun getTestBookCoverState(
    book: BookDataModel,
    seenCompletedAt: Long?,
): BookCoverState {
    val readAt = book.chapters.mapNotNull { chapter -> chapter.readUpdatedAt }
    return BookCoverState(
        bookId = book.id,
        readShare = if (book.chapters.isEmpty()) 0f else readAt.size.toFloat() / book.chapters.size,
        finale = when {
            !book.isRead -> BookFinaleState.NOT_FINISHED
            seenCompletedAt == readAt.max() -> BookFinaleState.SEEN
            else -> BookFinaleState.WAITING_TO_BE_SEEN
        },
    )
}
