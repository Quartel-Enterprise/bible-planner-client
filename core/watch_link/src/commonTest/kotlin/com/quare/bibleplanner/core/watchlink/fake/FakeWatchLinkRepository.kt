package com.quare.bibleplanner.core.watchlink.fake

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalFailure
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPollResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkSignInResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkStartResult
import com.quare.bibleplanner.core.watchlink.domain.repository.WatchLinkRepository

// onPoll and onSignIn get the number of the call, starting at 1.
internal class FakeWatchLinkRepository(
    private val startResult: WatchLinkStartResult = WatchLinkStartResult.Failed,
    private val approvalResult: WatchLinkApprovalResult =
        WatchLinkApprovalResult.Refused(WatchLinkApprovalFailure.UNAVAILABLE),
    private val onPoll: suspend (Int) -> WatchLinkPollResult = { WatchLinkPollResult.Pending },
    private val onSignIn: suspend (Int) -> WatchLinkSignInResult = { WatchLinkSignInResult.SIGNED_IN },
) : WatchLinkRepository {
    val polledTokens = mutableListOf<String>()
    val signInTokens = mutableListOf<String>()
    val approvedCodes = mutableListOf<String>()

    override suspend fun start(): WatchLinkStartResult = startResult

    override suspend fun fetchPollResult(pollToken: String): WatchLinkPollResult {
        polledTokens += pollToken
        return onPoll(polledTokens.size)
    }

    override suspend fun signIn(tokenHash: String): WatchLinkSignInResult {
        signInTokens += tokenHash
        return onSignIn(signInTokens.size)
    }

    override suspend fun fetchApproval(code: String): WatchLinkApprovalResult {
        approvedCodes += code
        return approvalResult
    }
}
