package com.quare.bibleplanner.core.watchlink.domain.model

sealed interface WatchLinkApprovalResult {
    data class Approved(
        val deviceName: String,
    ) : WatchLinkApprovalResult

    data class Refused(
        val failure: WatchLinkApprovalFailure,
    ) : WatchLinkApprovalResult
}
