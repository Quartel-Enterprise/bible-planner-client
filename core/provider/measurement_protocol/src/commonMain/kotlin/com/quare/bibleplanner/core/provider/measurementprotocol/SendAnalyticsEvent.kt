package com.quare.bibleplanner.core.provider.measurementprotocol

internal fun interface SendAnalyticsEvent {
    suspend operator fun invoke(event: AnalyticsEvent): SendAnalyticsEventResult
}
