package com.quare.bibleplanner.core.covers.domain.repository

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

/*
 * Why: a finale is seen for one completion of the book, told by when its last chapter was read. One unmarked and read
 * again is a new completion, so the finale goes back to unseen with nobody having to erase that it was seen, which
 * could reach a device whose chapters are still being synced.
 */
interface BookFinaleRepository {
    fun observeSeenCompletions(): Flow<Map<BookId, Long>>

    suspend fun markSeen(
        bookId: BookId,
        completedAt: Long,
    )
}
