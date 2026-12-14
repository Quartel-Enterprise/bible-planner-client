package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.MarkEpisodeNotListened
import com.quare.bibleplanner.core.model.book.BookId

internal class MarkEpisodeNotListenedUseCase(
    private val repository: EpisodeProgressRepository,
) : MarkEpisodeNotListened {
    override suspend fun invoke(
        bookId: BookId,
        episode: Int,
    ) {
        repository.markNotListened(
            bookId = bookId,
            episode = episode,
        )
    }
}
