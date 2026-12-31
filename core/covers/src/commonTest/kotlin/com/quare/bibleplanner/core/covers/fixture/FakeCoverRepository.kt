package com.quare.bibleplanner.core.covers.fixture

import com.quare.bibleplanner.core.covers.domain.model.BookCoverVerses
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.domain.repository.CoverRepository
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeCoverRepository : CoverRepository {
    val cover = MutableStateFlow<CoverAnimation?>(null)
    val verses = MutableStateFlow<BookCoverVerses?>(null)
    val observedCovers = mutableListOf<Pair<BookId, CoverKind>>()
    val observedVerses = mutableListOf<BookId>()
    var refreshCount = 0
        private set

    override fun observeCover(
        bookId: BookId,
        kind: CoverKind,
    ): Flow<CoverAnimation?> {
        observedCovers += bookId to kind
        return cover
    }

    override fun observeVerses(bookId: BookId): Flow<BookCoverVerses?> {
        observedVerses += bookId
        return verses
    }

    override suspend fun refresh() {
        refreshCount += 1
    }
}
