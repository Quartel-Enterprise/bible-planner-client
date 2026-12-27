package com.quare.bibleplanner.windows.bridge.appcheck

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/*
 * Why: Firebase has no App Check for Windows. A development build trades the project's debug token for a real one, which
 * the edge functions verify as any other; the app from the Store will prove itself in its own way.
 */
internal class DebugAppCheckTokenProvider(
    private val exchangeToken: ExchangeDebugToken,
    private val timeSource: TimeSource,
) : AppCheckTokenProvider {
    private val logger = Logger.withTag("AppCheck")

    // Why: renewed before it ends, or a request on its way could arrive with one that just did.
    private val margin: Duration = 5.minutes
    private val mutex = Mutex()
    private var token: String? = null
    private var endsAt: TimeMark? = null

    override suspend fun getToken(): String? = mutex.withLock {
        if (!isValidFor(margin)) renew()
        // Why: one that couldn't be renewed still serves until it ends.
        token.takeIf { isValidFor(Duration.ZERO) }
    }

    private fun isValidFor(duration: Duration): Boolean =
        endsAt?.let { end -> (end - duration).hasNotPassedNow() } == true

    private suspend fun renew() {
        suspendRunCatching { exchangeToken() }
            .onSuccess { exchanged ->
                token = exchanged.token
                endsAt = timeSource.markNow() + exchanged.lifetime
            }.onFailure { failure -> logger.w(failure) { "No App Check token" } }
    }
}
