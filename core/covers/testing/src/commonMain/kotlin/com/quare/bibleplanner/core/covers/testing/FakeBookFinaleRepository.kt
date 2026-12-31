package com.quare.bibleplanner.core.covers.testing

import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeBookFinaleRepository : BookFinaleRepository {
    val seenCompletions = MutableStateFlow(emptyMap<BookId, Long>())

    override fun observeSeenCompletions(): Flow<Map<BookId, Long>> = seenCompletions

    override suspend fun markSeen(
        bookId: BookId,
        completedAt: Long,
    ) {
        seenCompletions.update { completions -> completions + (bookId to completedAt) }
    }
}
