package com.quare.bibleplanner.wear.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.watch.domain.usecase.RefreshWatchData
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal class WearSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {
    private val refreshWatchData: RefreshWatchData by inject()

    override suspend fun doWork(): Result = when (refreshWatchData()) {
        SyncOnceResult.COMPLETED, SyncOnceResult.NOT_SIGNED_IN -> Result.success()
        SyncOnceResult.FAILED -> Result.retry()
    }
}
