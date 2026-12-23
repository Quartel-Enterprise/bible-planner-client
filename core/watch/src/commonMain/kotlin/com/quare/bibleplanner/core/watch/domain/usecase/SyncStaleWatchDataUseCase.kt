package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.date.CurrentTimestampProvider
import com.quare.bibleplanner.core.watch.domain.repository.WatchSyncRepository
import kotlinx.coroutines.flow.first
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/*
 * Why: with the app closed nothing tells the watch about a reading marked on the phone, and the person looks at the
 * Tile precisely to not open the app.
 */
internal class SyncStaleWatchDataUseCase(
    private val watchSyncRepository: WatchSyncRepository,
    private val currentTimestampProvider: CurrentTimestampProvider,
    private val scheduleStaleWatchSync: ScheduleStaleWatchSync,
) : SyncStaleWatchData {
    // Why: under the hour between two drawings, or the sync one of them started would still be fresh at the next.
    private val maxAge: Duration = 45.minutes

    override suspend fun invoke() {
        val lastSyncTimestamp = watchSyncRepository.observeLastSyncTimestamp().first()
        val isFresh = lastSyncTimestamp != null &&
            (currentTimestampProvider.getCurrentTimestamp() - lastSyncTimestamp).milliseconds < maxAge
        if (!isFresh) scheduleStaleWatchSync()
    }
}
