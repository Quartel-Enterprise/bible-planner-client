package com.quare.bibleplanner.feature.books.fixture

import com.quare.bibleplanner.core.covers.domain.repository.BookFinaleRepository
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class FakeBookFinaleRepository : BookFinaleRepository {
    val seenCompletions = MutableStateFlow(emptyMap<BookId, Long>())

    override fun observeSeenCompletions(): Flow<Map<BookId, Long>> = seenCompletions

    override suspend fun markSeen(
        bookId: BookId,
        completedAt: Long,
    ) {
        seenCompletions.update { completions -> completions + (bookId to completedAt) }
    }
}
