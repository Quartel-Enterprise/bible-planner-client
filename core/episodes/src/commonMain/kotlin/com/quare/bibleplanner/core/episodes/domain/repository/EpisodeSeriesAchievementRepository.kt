package com.quare.bibleplanner.core.episodes.domain.repository

import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

// Why: the series is celebrated once per episode count, so episodes published later earn a new celebration.
interface EpisodeSeriesAchievementRepository {
    fun observeCelebratedEpisodeCount(bookId: BookId): Flow<Int?>

    suspend fun markCelebrated(
        bookId: BookId,
        episodeCount: Int,
    )
}
