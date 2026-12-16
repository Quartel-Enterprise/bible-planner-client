package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeVoteRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.SetEpisodeVote
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.suspendRunCatching

internal class SetEpisodeVoteUseCase(
    private val repository: EpisodeVoteRepository,
) : SetEpisodeVote {
    override suspend fun invoke(
        bookId: BookId,
        episode: Int,
        vote: EpisodeVoteModel?,
        language: Language,
    ): Boolean = suspendRunCatching {
        repository.setVote(
            bookId = bookId,
            episode = episode,
            vote = vote,
            language = language,
        )
    }.isSuccess
}
