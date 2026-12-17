package com.quare.bibleplanner.core.episodes.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

// Why: a vote tapped signed out, saved by ApplyKeptEpisodeVote if an account signs in soon after; null clears one.
fun interface KeepEpisodeVoteForSignIn {
    suspend operator fun invoke(
        bookId: BookId,
        episode: Int,
        vote: EpisodeVoteModel?,
        language: Language,
    )
}
