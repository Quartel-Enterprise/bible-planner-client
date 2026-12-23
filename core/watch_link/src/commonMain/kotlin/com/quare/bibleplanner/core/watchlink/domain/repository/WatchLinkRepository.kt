package com.quare.bibleplanner.core.watchlink.domain.repository

import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkApprovalResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPollResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkSignInResult
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkStartResult

internal interface WatchLinkRepository {
    suspend fun start(): WatchLinkStartResult

    suspend fun fetchPollResult(pollToken: String): WatchLinkPollResult

    suspend fun signIn(tokenHash: String): WatchLinkSignInResult

    suspend fun fetchApproval(code: String): WatchLinkApprovalResult
}
