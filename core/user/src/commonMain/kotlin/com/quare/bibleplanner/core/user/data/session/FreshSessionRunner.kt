package com.quare.bibleplanner.core.user.data.session

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.user.domain.exception.NotSignedInException
import com.quare.bibleplanner.core.user.domain.exception.SessionRenewalException
import com.quare.bibleplanner.core.user.domain.model.RemoteSessionState
import com.quare.bibleplanner.core.user.domain.usecase.CheckRemoteSessionState
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.auth.Auth
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/*
 * Why: the access token isn't refreshed while the app is in the background, so a call made after an
 * hour with the screen off is refused until the token is renewed. One instance is shared, so calls
 * refused together renew the session once: a refresh token is spent on use.
 */
class FreshSessionRunner(
    private val auth: Auth,
    private val checkRemoteSessionState: CheckRemoteSessionState,
    private val currentTimestampProvider: CurrentTimestampProvider,
) {
    private val renewalMutex = Mutex()
    private val expiryMargin: Duration = 1.minutes

    suspend fun <T> run(
        isUnauthorized: (Throwable) -> Boolean,
        call: suspend () -> T,
    ): T {
        // Why: after a while in the background the token has predictably expired, so it is renewed before the call.
        if (isSessionExpiring()) {
            renewSession(
                usedToken = auth.currentAccessTokenOrNull(),
                isRefusalOnly = true,
            )
        }
        val usedToken = auth.currentAccessTokenOrNull()
        val result = suspendRunCatching { call() }
        val failure = result.exceptionOrNull()
        if (failure == null || !isUnauthorized(failure) || auth.currentSessionOrNull() == null) {
            return result.getOrThrow()
        }
        renewSession(
            usedToken = usedToken,
            isRefusalOnly = false,
        )
        return call()
    }

    private fun isSessionExpiring(): Boolean {
        val expiresAt = auth.currentSessionOrNull()?.expiresAt ?: return false
        val now = currentTimestampProvider.getCurrentTimestamp().milliseconds
        return expiresAt.toEpochMilliseconds().milliseconds - now <= expiryMargin
    }

    /*
     * Why: a renewal ahead of the call only gives up on a refused session; any other failure (offline,
     * say) is left to the call itself, whose own error says what went wrong. A session the server
     * refuses is left to the app's own session handling, which signs the person out.
     */
    private suspend fun renewSession(
        usedToken: String?,
        isRefusalOnly: Boolean,
    ) {
        renewalMutex.withLock {
            if (auth.currentAccessTokenOrNull() != usedToken) return
            when (checkRemoteSessionState()) {
                RemoteSessionState.ACTIVE -> Unit

                // Why: Supabase's own auto-refresh may spend the same refresh token first, which renews the session.
                RemoteSessionState.REVOKED -> if (!isRenewedElsewhere(usedToken)) throw NotSignedInException()

                // Why: a rate limit or an auth server error is not the missing connection an IOException reads as.
                RemoteSessionState.UNKNOWN -> if (!isRefusalOnly) throw SessionRenewalException()
            }
        }
    }

    private fun isRenewedElsewhere(usedToken: String?): Boolean {
        val currentToken = auth.currentAccessTokenOrNull()
        return currentToken != null && currentToken != usedToken
    }
}
