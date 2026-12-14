package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeSeriesAchievementRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveCelebratedEpisodeCount
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

internal class ObserveCelebratedEpisodeCountUseCase(
    private val repository: EpisodeSeriesAchievementRepository,
) : ObserveCelebratedEpisodeCount {
    override fun invoke(bookId: BookId): Flow<Int?> = repository.observeCelebratedEpisodeCount(bookId)
}
