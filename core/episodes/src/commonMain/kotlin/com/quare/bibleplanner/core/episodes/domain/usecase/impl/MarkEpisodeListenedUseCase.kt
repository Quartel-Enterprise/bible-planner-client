package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeProgressRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.MarkEpisodeListened
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

internal class MarkEpisodeListenedUseCase(
    private val repository: EpisodeProgressRepository,
) : MarkEpisodeListened {
    override suspend fun invoke(
        bookId: BookId,
        episode: Int,
        language: Language,
    ) {
        repository.markListened(
            bookId = bookId,
            episode = episode,
            language = language,
        )
    }
}
