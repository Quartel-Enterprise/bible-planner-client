package com.quare.bibleplanner.wear.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.watch.domain.usecase.DownloadUpcomingChapters
import com.quare.bibleplanner.core.watch.domain.usecase.ObserveUpcomingChapters
import com.quare.bibleplanner.core.watch.domain.usecase.RefreshWatchData
import kotlinx.coroutines.flow.first
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal class WearSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {
    private val refreshWatchData: RefreshWatchData by inject()
    private val observeUpcomingChapters: ObserveUpcomingChapters by inject()
    private val downloadUpcomingChapters: DownloadUpcomingChapters by inject()

    override suspend fun doWork(): Result = when (refreshWatchData()) {
        // Why: here too, since the process may not live long enough for the app's own download to finish.
        SyncOnceResult.COMPLETED -> {
            downloadUpcomingChapters(observeUpcomingChapters().first())
            Result.success()
        }

        SyncOnceResult.NOT_SIGNED_IN -> Result.success()

        SyncOnceResult.FAILED -> Result.retry()
    }
}
