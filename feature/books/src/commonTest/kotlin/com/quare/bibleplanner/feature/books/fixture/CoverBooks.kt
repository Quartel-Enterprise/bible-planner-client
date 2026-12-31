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

// A stand-in for the real mapping, which core/covers has and tests, with the same rules.
internal fun getTestBookCoverState(
    book: BookDataModel,
    seenCompletedAt: Long?,
): BookCoverState {
    val chapters = book.chapters
    val completedAt = if (chapters.isNotEmpty() && chapters.all { it.isRead }) {
        chapters.maxOf { it.readUpdatedAt ?: 0L }
    } else {
        null
    }
    return BookCoverState(
        bookId = book.id,
        readShare = if (chapters.isEmpty()) 0f else chapters.count { it.isRead }.toFloat() / chapters.size,
        finale = when {
            completedAt == null -> BookFinaleState.NOT_FINISHED
            seenCompletedAt == null || seenCompletedAt < completedAt -> BookFinaleState.WAITING_TO_BE_SEEN
            else -> BookFinaleState.SEEN
        },
    )
}
