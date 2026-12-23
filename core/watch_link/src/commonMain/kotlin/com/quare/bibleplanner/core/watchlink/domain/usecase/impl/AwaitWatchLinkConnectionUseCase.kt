package com.quare.bibleplanner.core.watchlink.domain.usecase.impl

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkConnectionResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkModel
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPollResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkSignInResult
import com.quare.bibleplanner.core.watchlink.domain.repository.WatchLinkRepository
import com.quare.bibleplanner.core.watchlink.domain.usecase.AwaitWatchLinkConnection
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

internal class AwaitWatchLinkConnectionUseCase(
    private val repository: WatchLinkRepository,
) : AwaitWatchLinkConnection {
    // Why: a code approved in its last second can still be collected for two minutes after it expires.
    private val approvedLinkGrace: Duration = 2.minutes

    override suspend fun invoke(link: WatchLinkModel): WatchLinkConnectionResult {
        val tokenHash = withTimeoutOrNull(link.expiresIn + approvedLinkGrace) { awaitApproval(link) }
            ?: return WatchLinkConnectionResult.EXPIRED
        return signIn(
            tokenHash = tokenHash,
            retryInterval = link.pollInterval,
        )
    }

    /*
     * Why: a poll that fails (no internet for a moment, too many requests, a server error) says nothing about the
     * code, so only the server's own answer, or the time running out, ends the wait.
     */
    private suspend fun awaitApproval(link: WatchLinkModel): String? {
        while (true) {
            when (val poll = repository.fetchPollResult(link.pollToken)) {
                is WatchLinkPollResult.Approved -> return poll.tokenHash
                WatchLinkPollResult.Expired -> return null
                WatchLinkPollResult.Pending, WatchLinkPollResult.Failed -> delay(link.pollInterval)
            }
        }
    }

    // Why: the token is handed out only once, so a sign-in that didn't reach the server is tried again with it.
    private suspend fun signIn(
        tokenHash: String,
        retryInterval: Duration,
    ): WatchLinkConnectionResult {
        repeat(SIGN_IN_ATTEMPTS) { attempt ->
            if (attempt > 0) delay(retryInterval)
            when (repository.signIn(tokenHash)) {
                WatchLinkSignInResult.SIGNED_IN -> return WatchLinkConnectionResult.CONNECTED
                WatchLinkSignInResult.REFUSED -> return WatchLinkConnectionResult.FAILED
                WatchLinkSignInResult.UNAVAILABLE -> Unit
            }
        }
        return WatchLinkConnectionResult.FAILED
    }

    private companion object {
        const val SIGN_IN_ATTEMPTS = 5
    }
}
