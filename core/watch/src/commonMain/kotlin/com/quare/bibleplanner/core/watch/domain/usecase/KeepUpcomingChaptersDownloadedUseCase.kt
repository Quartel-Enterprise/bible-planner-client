package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import software.quare.connectivity.NetworkConnectivityObserver

internal class KeepUpcomingChaptersDownloadedUseCase(
    private val observeWatchPlan: ObserveWatchPlan,
    private val getSelectedVersionId: GetSelectedVersionIdFlow,
    private val watchAccountRepository: WatchAccountRepository,
    private val networkConnectivityObserver: NetworkConnectivityObserver,
    private val downloadUpcomingChapters: DownloadUpcomingChapters,
) : KeepUpcomingChaptersDownloaded {
    // Why: without an account the plan and the version are only this device's defaults, which connecting may replace.
    override suspend fun invoke() {
        combine(
            observeWatchPlan(),
            getSelectedVersionId(),
            watchAccountRepository.observeState(),
            networkConnectivityObserver.observe(),
        ) { plan, versionId, accountState, isOnline ->
            if (isOnline && accountState == WatchAccountState.CONNECTED) {
                plan.toUpcomingChapters(versionId)
            } else {
                emptyList()
            }
        }.distinctUntilChanged()
            .collectLatest { chapters -> if (chapters.isNotEmpty()) downloadUpcomingChapters() }
    }
}
