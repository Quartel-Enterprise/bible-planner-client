package com.quare.bibleplanner.core.watch.domain.usecase

import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import software.quare.connectivity.NetworkConnectivityObserver

internal class KeepUpcomingChaptersDownloadedUseCase(
    private val observeWatchPlan: ObserveWatchPlan,
    private val getSelectedVersionId: GetSelectedVersionIdFlow,
    private val watchAccountRepository: WatchAccountRepository,
    private val watchSyncRepository: WatchSyncRepository,
    private val networkConnectivityObserver: NetworkConnectivityObserver,
    private val downloadUpcomingChapters: DownloadUpcomingChapters,
) : KeepUpcomingChaptersDownloaded {
    // Why: the app's start launches it with the syncs, and a failure thrown here would end them too.
    override suspend fun invoke() {
        suspendRunCatching { keepDownloaded() }
            .onFailure { throwable -> Logger.e(throwable) { "The upcoming chapters stopped downloading" } }
    }

    // Why: until the first sync the plan and the version are only this device's defaults, which the account's replace.
    private suspend fun keepDownloaded() {
        combine(
            observeWatchPlan(),
            getSelectedVersionId(),
            watchAccountRepository.observeState(),
            watchSyncRepository.observeLastSyncTimestamp(),
            networkConnectivityObserver.observe(),
        ) { plan, versionId, accountState, lastSyncTimestamp, isOnline ->
            if (isOnline && lastSyncTimestamp != null && accountState == WatchAccountState.CONNECTED) {
                plan.toUpcomingChapters(versionId)
            } else {
                emptyList()
            }
        }.distinctUntilChanged()
            .collectLatest { chapters -> if (chapters.isNotEmpty()) downloadUpcomingChapters() }
    }
}
