package com.quare.bibleplanner.windows.bridge.reporting

internal fun interface SendAnalyticsEvent {
    suspend operator fun invoke(event: AnalyticsEvent)
}
