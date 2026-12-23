package com.quare.bibleplanner.core.watchlink.domain.usecase.impl

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.watchlink.domain.WatchConnectedNotifier
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneReply
import com.quare.bibleplanner.core.watchlink.domain.usecase.AnswerPairedWatch
import com.quare.bibleplanner.core.watchlink.domain.usecase.AnswerWatchLinkRequest

internal class AnswerPairedWatchUseCase(
    private val answerWatchLinkRequest: AnswerWatchLinkRequest,
    private val trackEvent: TrackEvent,
    private val watchConnectedNotifier: WatchConnectedNotifier,
) : AnswerPairedWatch {
    override suspend fun invoke(code: String): WatchLinkPhoneReply {
        val answer = answerWatchLinkRequest(code)
        answer.connectedWatchName?.let { watchName ->
            trackEvent(
                name = AnalyticsEventNames.WATCH_CONNECTED,
                params = mapOf(AnalyticsParams.SOURCE to SOURCE_VALUE),
            )
            watchConnectedNotifier.notify(watchName)
        }
        return answer.reply
    }

    private companion object {
        const val SOURCE_VALUE = "paired_phone"
    }
}
