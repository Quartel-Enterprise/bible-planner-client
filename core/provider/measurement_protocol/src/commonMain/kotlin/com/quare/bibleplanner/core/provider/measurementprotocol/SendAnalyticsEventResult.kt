package com.quare.bibleplanner.core.provider.measurementprotocol

internal enum class SendAnalyticsEventResult {
    Sent,

    // Why: the request didn't get through, so the same event may go out later.
    Unreachable,

    // Why: the event itself can't be sent, and trying again would only hold the ones behind it.
    Failed,
}
