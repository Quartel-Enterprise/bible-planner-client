package com.quare.bibleplanner.core.watchlink.domain.model

internal sealed interface WatchLinkPollResult {
    data object Pending : WatchLinkPollResult

    data class Approved(
        val tokenHash: String,
    ) : WatchLinkPollResult

    data object Expired : WatchLinkPollResult

    data object Failed : WatchLinkPollResult
}
