package com.quare.bibleplanner.core.episodes.fake

import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeSeriesAchievementRepository
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeEpisodeSeriesAchievementRepository(
    initialCounts: Map<BookId, Int>,
) : EpisodeSeriesAchievementRepository {
    val counts = MutableStateFlow(initialCounts)
    val marks = mutableListOf<Pair<BookId, Int>>()

    override fun observeCelebratedEpisodeCount(bookId: BookId): Flow<Int?> = counts.map { current -> current[bookId] }

    override suspend fun markCelebrated(
        bookId: BookId,
        episodeCount: Int,
    ) {
        marks += bookId to episodeCount
        counts.value += bookId to episodeCount
    }
}
