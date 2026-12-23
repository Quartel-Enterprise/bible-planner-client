package com.quare.bibleplanner.core.watchlink.domain.model

data class WatchLinkPhoneAnswerModel(
    val reply: WatchLinkPhoneReply,
    // Why: null unless this answer connected the watch, which is when the phone shows its notice.
    val connectedWatchName: String?,
)
