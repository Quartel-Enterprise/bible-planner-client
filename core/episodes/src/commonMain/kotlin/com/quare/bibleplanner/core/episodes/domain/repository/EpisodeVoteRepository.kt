package com.quare.bibleplanner.core.episodes.domain.repository

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.Flow

interface EpisodeVoteRepository {
    // Why: null when there is no vote, no account, or the server couldn't be asked yet.
    fun observeVote(
        bookId: BookId,
        episode: Int,
    ): Flow<EpisodeVoteModel?>

    // Why: throws when there is no account or the server refused; the observed vote is back to what it was then.
    suspend fun setVote(
        bookId: BookId,
        episode: Int,
        vote: EpisodeVoteModel?,
        language: Language,
    )

    suspend fun keepVoteForSignIn(
        bookId: BookId,
        episode: Int,
        vote: EpisodeVoteModel?,
        language: Language,
    )

    // Why: saves the vote kept for sign-in when it was tapped a short while ago, and drops an older one either way.
    suspend fun applyVoteKeptForSignIn()
}
