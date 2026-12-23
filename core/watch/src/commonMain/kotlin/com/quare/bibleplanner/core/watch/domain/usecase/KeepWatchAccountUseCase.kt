package com.quare.bibleplanner.core.watch.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.user.domain.usecase.ObserveSettledUserId
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import kotlinx.coroutines.flow.first

internal class KeepWatchAccountUseCase(
    private val observeSettledUserId: ObserveSettledUserId,
    private val watchAccountRepository: WatchAccountRepository,
    private val clearWatchData: ClearWatchData,
    private val trackEvent: TrackEvent,
) : KeepWatchAccount {
    private val logger = Logger.withTag(LOG_TAG)

    override suspend fun invoke() {
        observeSettledUserId().collect { userId ->
            if (userId == null) endAccount() else watchAccountRepository.setState(WatchAccountState.CONNECTED)
        }
    }

    // Why: the end is only saved after the wipe, so one that fails or dies halfway runs again on the next launch.
    private suspend fun endAccount() {
        if (watchAccountRepository.observeState().first() != WatchAccountState.CONNECTED) return
        suspendRunCatching { clearWatchData() }.onFailure { throwable ->
            logger.e(throwable) { "Could not erase the data of the account that ended" }
            return
        }
        watchAccountRepository.setState(WatchAccountState.ENDED)
        trackEvent(
            name = AnalyticsEventNames.WATCH_SESSION_ENDED,
            params = emptyMap(),
        )
    }

    private companion object {
        const val LOG_TAG = "WatchAccount"
    }
}
