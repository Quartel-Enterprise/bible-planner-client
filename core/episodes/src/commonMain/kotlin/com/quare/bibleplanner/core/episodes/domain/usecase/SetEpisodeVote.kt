package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

// Why: a null vote clears it; returns whether the server saved it.
fun interface SetEpisodeVote {
    suspend operator fun invoke(
        bookId: BookId,
        episode: Int,
        vote: EpisodeVoteModel?,
        language: Language,
    ): Boolean
}
