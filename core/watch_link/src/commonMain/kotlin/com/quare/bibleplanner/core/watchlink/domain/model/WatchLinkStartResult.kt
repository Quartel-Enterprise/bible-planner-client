package com.quare.bibleplanner.core.watchlink.domain.model

sealed interface WatchLinkStartResult {
    data class Started(
        val link: WatchLinkModel,
    ) : WatchLinkStartResult

    data object NoConnection : WatchLinkStartResult

    data object Failed : WatchLinkStartResult
}
