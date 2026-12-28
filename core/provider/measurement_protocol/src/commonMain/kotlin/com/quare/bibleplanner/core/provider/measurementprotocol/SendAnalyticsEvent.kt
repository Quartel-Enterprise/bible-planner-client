package com.quare.bibleplanner.core.provider.measurementprotocol

// Why: false when the event didn't go out, for whoever wants to try again.
internal fun interface SendAnalyticsEvent {
    suspend operator fun invoke(event: AnalyticsEvent): Boolean
}
