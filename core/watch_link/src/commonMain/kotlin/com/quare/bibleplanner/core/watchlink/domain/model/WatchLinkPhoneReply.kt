package com.quare.bibleplanner.core.watchlink.domain.model

// Why: the watch reads it by name from an app that may be older or newer, so an entry is never renamed.
enum class WatchLinkPhoneReply {
    APPROVED,
    SIGNED_OUT,
    ACCOUNT_WITHOUT_EMAIL,
    FAILED,
}
