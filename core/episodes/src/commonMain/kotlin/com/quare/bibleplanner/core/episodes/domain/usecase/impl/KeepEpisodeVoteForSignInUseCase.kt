package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeVoteRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.KeepEpisodeVoteForSignIn
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

internal class KeepEpisodeVoteForSignInUseCase(
    private val repository: EpisodeVoteRepository,
) : KeepEpisodeVoteForSignIn {
    override suspend fun invoke(
        bookId: BookId,
        episode: Int,
        vote: EpisodeVoteModel?,
        language: Language,
    ) {
        repository.keepVoteForSignIn(
            bookId = bookId,
            episode = episode,
            vote = vote,
            language = language,
        )
    }
}
