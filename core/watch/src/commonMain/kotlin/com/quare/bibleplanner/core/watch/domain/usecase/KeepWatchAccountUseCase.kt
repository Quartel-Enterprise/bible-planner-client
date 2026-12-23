package com.quare.bibleplanner.core.watch.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.model.SettledSession
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledSession
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the data goes away with a sign-out, but not with a session that only vanished, since marks made offline exist
 * nowhere else. Then it waits for its account, and another one erases it before anything is synced.
 */
internal class KeepWatchAccountUseCase(
    private val observeSettledSession: ObserveSettledSession,
    private val watchAccountRepository: WatchAccountRepository,
    private val clearWatchData: ClearWatchData,
    private val watchDataLock: WatchDataLock,
    private val trackEvent: TrackEvent,
) : KeepWatchAccount {
    private val logger = Logger.withTag(LOG_TAG)
    private val initialBackoff: Duration = 5.seconds
    private val maxBackoff: Duration = 5.minutes

    // Why: an erase that keeps failing gives way to whoever connects meanwhile, which erases the data first too.
    override suspend fun invoke() {
        observeSettledSession().collectLatest { session ->
            when (session) {
                is SettledSession.SignedIn -> connect(session.userId)
                SettledSession.SignedOut -> endAccount()
                SettledSession.Missing -> keepDataOrFinishEnd()
            }
        }
    }

    private suspend fun connect(userId: String) {
        if (hasDataOfEndedAccount(userId)) eraseDataOfPreviousAccount()
        watchAccountRepository.setConnected(userId)
    }

    // Why: saved as connected, the sync would run for the new account with what the previous one had pending.
    private suspend fun eraseDataOfPreviousAccount() {
        if (getState() == WatchAccountState.CONNECTED) watchAccountRepository.setState(WatchAccountState.INTERRUPTED)
        eraseData()
    }

    private suspend fun hasDataOfEndedAccount(userId: String): Boolean = when (getState()) {
        WatchAccountState.ENDING -> true

        WatchAccountState.CONNECTED, WatchAccountState.INTERRUPTED ->
            watchAccountRepository.getLastConnectedUserId() != userId

        WatchAccountState.NEVER_CONNECTED, WatchAccountState.ENDED -> false
    }

    private suspend fun endAccount() {
        val state = getState()
        if (state == WatchAccountState.NEVER_CONNECTED || state == WatchAccountState.ENDED) return
        watchAccountRepository.setState(WatchAccountState.ENDING)
        finishEnd()
    }

    private suspend fun keepDataOrFinishEnd() {
        when (getState()) {
            WatchAccountState.ENDING -> finishEnd()
            WatchAccountState.CONNECTED -> watchAccountRepository.setState(WatchAccountState.INTERRUPTED)
            else -> Unit
        }
    }

    private suspend fun finishEnd() {
        eraseData()
        watchAccountRepository.setState(WatchAccountState.ENDED)
        trackEvent(
            name = AnalyticsEventNames.WATCH_SESSION_ENDED,
            params = emptyMap(),
        )
    }

    private suspend fun eraseData() {
        var backoff = initialBackoff
        while (true) {
            suspendRunCatching { watchDataLock.hold { clearWatchData() } }
                .onSuccess { return }
                .onFailure { throwable ->
                    logger.e(throwable) { "Could not erase the data of the account that ended; retrying in $backoff" }
                }
            delay(backoff)
            backoff = (backoff * BACKOFF_FACTOR).coerceAtMost(maxBackoff)
        }
    }

    private suspend fun getState(): WatchAccountState = watchAccountRepository.observeState().first()

    private companion object {
        const val LOG_TAG = "WatchAccount"
        const val BACKOFF_FACTOR = 2
    }
}
