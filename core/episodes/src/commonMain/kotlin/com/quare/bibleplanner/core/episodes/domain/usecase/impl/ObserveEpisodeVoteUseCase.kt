package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeVoteRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.ObserveEpisodeVote
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow

internal class ObserveEpisodeVoteUseCase(
    private val repository: EpisodeVoteRepository,
) : ObserveEpisodeVote {
    override fun invoke(
        bookId: BookId,
        episode: Int,
    ): Flow<EpisodeVoteModel?> = repository.observeVote(
        bookId = bookId,
        episode = episode,
    )
}
