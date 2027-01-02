package com.quare.bibleplanner.core.user.data.session

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.user.domain.BackgroundSession
import com.quare.bibleplanner.core.utils.suspendRunCatching
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class BackgroundSessionImpl(
    private val auth: Auth,
    private val freshSessionRunner: FreshSessionRunner,
) : BackgroundSession {
    private val logger = Logger.withTag(LOG_TAG)

    /*
     * Why: only a dropped session (Initializing) is loaded again; the client retries a failed refresh by itself. The
     * auto refresh stays off, since the client starts it when the app is back in the foreground.
     */
    override suspend fun prepare(): Boolean = suspendRunCatching {
        if (auth.sessionStatus.value is SessionStatus.Initializing) {
            auth.loadFromStorage(autoRefresh = false)
        }
        freshSessionRunner.run(
            isUnauthorized = { false },
            call = ::isHeld,
        )
    }.onFailure { error -> logger.w(error) { "No session to work with in the background" } }
        .getOrDefault(false)

    override fun isHeld(): Boolean = auth.currentSessionOrNull() != null

    override fun observeIsHeld(): Flow<Boolean> = auth.sessionStatus
        .map { status -> status is SessionStatus.Authenticated }
        .distinctUntilChanged()

    private companion object {
        const val LOG_TAG = "BackgroundSession"
    }
}
