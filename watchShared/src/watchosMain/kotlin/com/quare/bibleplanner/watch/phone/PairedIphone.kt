package com.quare.bibleplanner.watch.phone

import co.touchlab.kermit.Logger
import kotlinx.cinterop.UnsafeNumber
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import platform.Foundation.NSError
import platform.WatchConnectivity.WCErrorCodeCompanionAppNotInstalled
import platform.WatchConnectivity.WCErrorCodeNotReachable
import platform.WatchConnectivity.WCSession
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

// Why: one for the whole app, since watchOS gives it a single session with the iPhone and a single delegate.
internal class PairedIphone {
    // Why: right after the app opens, watchOS still takes a moment to find an iPhone that is near.
    private val reachTimeout: Duration = 5.seconds

    // Why: the session keeps only a weak reference to its delegate.
    private val sessionDelegate = PairedIphoneSessionDelegate()
    private val session = WCSession.defaultSession

    val isReachable: Boolean get() = sessionDelegate.isReachable.value

    fun start() {
        session.delegate = sessionDelegate
        session.activateSession()
    }

    /*
     * Why: iOS starts the app in the background to answer, so it doesn't have to be open there. The time to answer only
     * counts once the iPhone is found, or finding it would leave too little for the app to start.
     */
    suspend fun fetchAnswer(
        message: Map<Any?, *>,
        replyTimeout: Duration,
    ): PairedIphoneAnswer {
        val isReachable = withTimeoutOrNull(reachTimeout) {
            sessionDelegate.isActivated.first { isActivated -> isActivated }
            if (!session.companionAppInstalled) return@withTimeoutOrNull false
            sessionDelegate.isReachable.first { isReachable -> isReachable }
        } ?: false
        return when {
            isReachable -> withTimeoutOrNull(replyTimeout) { send(message) } ?: PairedIphoneAnswer.Failed
            sessionDelegate.isActivated.value && !session.companionAppInstalled -> PairedIphoneAnswer.AppMissing
            else -> PairedIphoneAnswer.OutOfReach
        }
    }

    private suspend fun send(message: Map<Any?, *>): PairedIphoneAnswer {
        val answer = CompletableDeferred<PairedIphoneAnswer>()
        session.sendMessage(
            message = message,
            replyHandler = { reply -> answer.complete(PairedIphoneAnswer.Received(reply.orEmpty())) },
            errorHandler = { error -> answer.complete(error.toAnswer()) },
        )
        return answer.await()
    }

    @OptIn(UnsafeNumber::class)
    private fun NSError?.toAnswer(): PairedIphoneAnswer {
        Logger.w { "The iPhone didn't answer: ${this?.localizedDescription}" }
        return when (this?.code) {
            WCErrorCodeNotReachable -> PairedIphoneAnswer.OutOfReach
            WCErrorCodeCompanionAppNotInstalled -> PairedIphoneAnswer.AppMissing
            else -> PairedIphoneAnswer.Failed
        }
    }
}
