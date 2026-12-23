package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.provider.room.dao.DayDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import software.quare.connectivity.NetworkConnectivityObserver

internal class ObserveQueuedMarksUseCase(
    private val dayDao: DayDao,
    private val networkConnectivityObserver: NetworkConnectivityObserver,
) : ObserveQueuedMarks {
    // Why: every mark on the watch, of a day or of one passage, also writes its day's row, so days count the marks.
    override fun invoke(): Flow<Int?> = combine(
        networkConnectivityObserver.observe(),
        dayDao.getPendingDayMetaSyncFlow(),
    ) { isOnline, pendingDays ->
        if (isOnline) null else pendingDays.size
    }.distinctUntilChanged()
}
