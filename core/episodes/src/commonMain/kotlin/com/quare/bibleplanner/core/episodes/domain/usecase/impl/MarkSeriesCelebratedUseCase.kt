package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeSeriesAchievementRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.MarkSeriesCelebrated
import com.quare.bibleplanner.core.model.book.BookId

internal class MarkSeriesCelebratedUseCase(
    private val repository: EpisodeSeriesAchievementRepository,
) : MarkSeriesCelebrated {
    override suspend fun invoke(
        bookId: BookId,
        episodeCount: Int,
    ) {
        repository.markCelebrated(
            bookId = bookId,
            episodeCount = episodeCount,
        )
    }
}
