package com.quare.bibleplanner.core.provider.appcheck

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.appcheck.domain.service.AppCheckTokenProvider
import com.quare.bibleplanner.core.provider.appcheck.domain.service.LoadAppCheckToken
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.suspendRunCatching
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeMark
import kotlin.time.TimeSource

// Why: Firebase has no App Check SDK for the JVM (the Windows app's process, the agent CLI), so none keeps the token.
class CachedAppCheckTokenProvider(
    private val loadToken: LoadAppCheckToken,
    // Why: every edge function call asks for a token, and one that can't be had must not hold each of them back again.
    private val retryDelay: Duration,
    private val timeSource: TimeSource,
    private val applicationScope: ApplicationScope,
) : AppCheckTokenProvider {
    private val logger = Logger.withTag("AppCheck")

    // Why: renewed before it ends, or a request on its way could arrive with one that just did.
    private val margin: Duration = 5.minutes
    private val mutex = Mutex()
    private var token: String? = null
    private var endsAt: TimeMark? = null
    private var retryAt: TimeMark? = null
    private var renewal: Job? = null

    override suspend fun getToken(): String? {
        /*
         * Why: in a scope of its own, since a caller that gives up (the episodes after ten seconds) must neither lose what
         * the loader is about to answer (the Microsoft Store, Firebase) nor make the next caller start over.
         */
        val currentRenewal = mutex.withLock {
            renewal?.takeIf(Job::isActive) ?: startRenewalOrNull().also { started -> renewal = started }
        }
        currentRenewal?.join()
        // Why: one that couldn't be renewed still serves until it ends.
        return mutex.withLock { token.takeIf { isValidFor(Duration.ZERO) } }
    }

    private fun startRenewalOrNull(): Job? =
        if (isValidFor(margin) || retryAt?.hasNotPassedNow() == true) null else applicationScope.launch { renew() }

    private fun isValidFor(duration: Duration): Boolean =
        endsAt?.let { end -> (end - duration).hasNotPassedNow() } == true

    private suspend fun renew() {
        val result = suspendRunCatching { loadToken() }
        mutex.withLock {
            // Why: after a success too, since a token that comes with only minutes left is due for renewal at once.
            retryAt = timeSource.markNow() + retryDelay
            result
                .onSuccess { loaded ->
                    token = loaded.token
                    endsAt = timeSource.markNow() + loaded.lifetime
                }.onFailure { failure -> logger.w(failure) { "No App Check token" } }
        }
    }
}
