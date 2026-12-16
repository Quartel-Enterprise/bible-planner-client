package com.quare.bibleplanner.core.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.repository.EpisodeVoteRepository
import com.quare.bibleplanner.core.episodes.domain.usecase.ApplyKeptEpisodeVote
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.flow.filterNotNull

// Why: a vote the server refuses here is dropped, as a refused tap is; nothing on screen waits for it.
internal class ApplyKeptEpisodeVoteUseCase(
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val repository: EpisodeVoteRepository,
) : ApplyKeptEpisodeVote {
    override suspend fun invoke() {
        observeAuthenticatedUserId()
            .filterNotNull()
            .collect { suspendRunCatching { repository.applyVoteKeptForSignIn() } }
    }
}
