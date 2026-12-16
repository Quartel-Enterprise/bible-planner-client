package com.quare.bibleplanner.core.episodes.fake

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeVoteRepository
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal class FakeEpisodeVoteRepository : EpisodeVoteRepository {
    val votes = MutableStateFlow<Map<Pair<BookId, Int>, EpisodeVoteModel?>>(emptyMap())
    val setVotes = mutableListOf<EpisodeVoteSetCall>()
    var setVoteError: Throwable? = null
    val keptVotes = mutableListOf<EpisodeVoteSetCall>()
    var appliedKeptVoteCount = 0
    var applyKeptVoteError: Throwable? = null

    override fun observeVote(
        bookId: BookId,
        episode: Int,
    ): Flow<EpisodeVoteModel?> = votes.map { latest -> latest[bookId to episode] }

    override suspend fun setVote(
        bookId: BookId,
        episode: Int,
        vote: EpisodeVoteModel?,
        language: Language,
    ) {
        setVotes += EpisodeVoteSetCall(
            bookId = bookId,
            episode = episode,
            vote = vote,
            language = language,
        )
        setVoteError?.let { throw it }
        votes.value += (bookId to episode) to vote
    }

    override suspend fun keepVoteForSignIn(
        bookId: BookId,
        episode: Int,
        vote: EpisodeVoteModel?,
        language: Language,
    ) {
        keptVotes += EpisodeVoteSetCall(
            bookId = bookId,
            episode = episode,
            vote = vote,
            language = language,
        )
    }

    override suspend fun applyVoteKeptForSignIn() {
        appliedKeptVoteCount++
        applyKeptVoteError?.let { throw it }
    }
}
