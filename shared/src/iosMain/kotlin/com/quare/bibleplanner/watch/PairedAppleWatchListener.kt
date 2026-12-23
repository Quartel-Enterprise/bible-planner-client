package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.watchlink.domain.model.PairedAppleWatchMessage
import com.quare.bibleplanner.core.watchlink.domain.model.WatchLinkPhoneReply
import com.quare.bibleplanner.core.watchlink.domain.usecase.AnswerPairedWatch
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
    // Why: started on every launch, while most people have no Apple Watch to send a message.
    private val answerPairedWatch: Lazy<AnswerPairedWatch>,
    private val watchPhoneLinkOpener: Lazy<WatchPhoneLinkOpener>,
    private val applicationScope: ApplicationScope,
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
        (message[PairedAppleWatchMessage.URL_KEY] as? String)?.let(watchPhoneLinkOpener.value::open)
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
                val answer =
                    withTimeoutOrNull(answerTimeLimit) { answerPairedWatch.value(code) } ?: WatchLinkPhoneReply.FAILED
                reply(mapOf(PairedAppleWatchMessage.REPLY_KEY to answer.name))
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

    private companion object {
        const val TASK_NAME = "watch_link_approval"
    }
}
