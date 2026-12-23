package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.watchlink.domain.model.PairedAppleWatchMessage
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneReply
import com.quare.bibleplanner.core.watchlink.domain.usecase.AnswerWatchLinkRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import platform.UIKit.UIApplication
import platform.UIKit.UIBackgroundTaskInvalid
import platform.WatchConnectivity.WCSession
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the paired Apple Watch asks for the account here, and iOS starts the app in the background to answer it. The system
 * only delivers a message between an app and its own watch app, so no confirmation is asked.
 */
internal class PairedAppleWatchListener(
    private val answerWatchLinkRequest: AnswerWatchLinkRequest,
    private val watchPhoneLinkOpener: WatchPhoneLinkOpener,
    private val watchConnectedNotice: WatchConnectedNotice,
    private val applicationScope: ApplicationScope,
    private val trackEvent: TrackEvent,
) {
    // Why: iOS gives the background about 30 seconds and ends an app that takes longer, and the watch waits no more than that.
    private val answerTimeLimit = 25.seconds

    // Why: the session keeps only a weak reference to its delegate.
    private val sessionDelegate = PairedAppleWatchSessionDelegate(onMessage = ::handleMessage)

    // Why: an iPad pairs with no watch.
    fun start() {
        if (!WCSession.isSupported()) return
        WCSession.defaultSession.run {
            delegate = sessionDelegate
            activateSession()
        }
    }

    private fun handleMessage(
        message: Map<Any?, *>,
        reply: (Map<Any?, *>) -> Unit,
    ) {
        (message[PairedAppleWatchMessage.URL_KEY] as? String)?.let(watchPhoneLinkOpener::open)
        val code = message[PairedAppleWatchMessage.CODE_KEY] as? String
        if (code == null) {
            reply(emptyMap<Any?, Any>())
        } else {
            answer(
                code = code,
                reply = reply,
            )
        }
    }

    /*
     * Why: the app may be in the background, and iOS would suspend it before the server answers. The task begins before
     * the hop to the main thread, which iOS could suspend the app ahead of.
     */
    private fun answer(
        code: String,
        reply: (Map<Any?, *>) -> Unit,
    ) {
        val endBackgroundTask = createBackgroundTask()
        applicationScope.launch(Dispatchers.Main) {
            try {
                val answer = withTimeoutOrNull(answerTimeLimit) { createReply(code) } ?: WatchLinkPhoneReply.FAILED.name
                reply(mapOf(PairedAppleWatchMessage.REPLY_KEY to answer))
            } finally {
                endBackgroundTask()
            }
        }
    }

    private fun createBackgroundTask(): () -> Unit {
        var task = UIBackgroundTaskInvalid
        val end = {
            if (task != UIBackgroundTaskInvalid) UIApplication.sharedApplication.endBackgroundTask(task)
            task = UIBackgroundTaskInvalid
        }
        task = UIApplication.sharedApplication.beginBackgroundTaskWithName(
            taskName = TASK_NAME,
            expirationHandler = end,
        )
        return end
    }

    private suspend fun createReply(code: String): String {
        val answer = answerWatchLinkRequest(code)
        answer.connectedWatchName?.let { watchName ->
            trackEvent(
                name = AnalyticsEventNames.WATCH_CONNECTED,
                params = mapOf(AnalyticsParams.SOURCE to SOURCE_VALUE),
            )
            watchConnectedNotice.show(watchName)
        }
        return answer.reply.name
    }

    private companion object {
        const val TASK_NAME = "watch_link_approval"
        const val SOURCE_VALUE = "paired_phone"
    }
}
