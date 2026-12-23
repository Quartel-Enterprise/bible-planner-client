package com.quare.bibleplanner.core.watchlink.domain.model

/*
 * Why: the keys of the messages between the iPhone's app and the Apple Watch's. Either may be older than the other, so a
 * key is never renamed.
 */
object PairedAppleWatchMessage {
    const val CODE_KEY = "watch_link_code"
    const val URL_KEY = "url"

    // Why: a WatchLinkPhoneReply's name, in the answer to CODE_KEY.
    const val REPLY_KEY = "reply"
}
