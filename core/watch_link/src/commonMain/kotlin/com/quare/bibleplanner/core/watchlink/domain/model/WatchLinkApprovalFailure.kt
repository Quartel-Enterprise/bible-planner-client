package com.quare.bibleplanner.core.watchlink.domain.model

enum class WatchLinkApprovalFailure {
    INVALID_CODE,
    TOO_MANY_ATTEMPTS,
    ACCOUNT_WITHOUT_EMAIL,
    NO_CONNECTION,
    UNAVAILABLE,
}
