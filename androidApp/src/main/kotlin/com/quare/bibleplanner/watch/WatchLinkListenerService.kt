package com.quare.bibleplanner.watch

import com.google.android.gms.tasks.Task
import com.google.android.gms.wearable.WearableListenerService
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.watchlink.domain.model.WatchPhoneChannel
import com.quare.bibleplanner.core.watchlink.domain.usecase.AnswerWatchLinkRequest
import kotlinx.coroutines.async
import kotlinx.coroutines.tasks.asTask
import org.koin.android.ext.android.inject

/*
 * Why: Google Play services only delivers a message between two apps with the same id and signing key, so the code
 * that arrives here comes from this app on a watch paired with this phone, and no confirmation is asked.
 */
class WatchLinkListenerService : WearableListenerService() {
    private val answerWatchLinkRequest: AnswerWatchLinkRequest by inject()
    private val watchConnectedNotifier: WatchConnectedNotifier by inject()
    private val applicationScope: ApplicationScope by inject()
    private val trackEvent: TrackEvent by inject()

    override fun onRequest(
        nodeId: String,
        path: String,
        request: ByteArray,
    ): Task<ByteArray>? = if (path == WatchPhoneChannel.APPROVE_PATH) {
        applicationScope.async { createReply(request.decodeToString()).encodeToByteArray() }.asTask()
    } else {
        null
    }

    private suspend fun createReply(code: String): String {
        val answer = answerWatchLinkRequest(code)
        answer.connectedWatchName?.let { watchName ->
            trackEvent(
                name = AnalyticsEventNames.WATCH_CONNECTED,
                params = mapOf(AnalyticsParams.SOURCE to SOURCE_VALUE),
            )
            watchConnectedNotifier.notify(watchName)
        }
        return answer.reply.name
    }

    private companion object {
        const val SOURCE_VALUE = "paired_phone"
    }
}
