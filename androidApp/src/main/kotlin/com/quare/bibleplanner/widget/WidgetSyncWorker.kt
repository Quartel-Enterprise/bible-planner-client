package com.quare.bibleplanner.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.sync.domain.usecase.SyncOnce
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

internal class WidgetSyncWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params),
    KoinComponent {
    private val syncOnce: SyncOnce by inject()

    override suspend fun doWork(): Result = when (syncOnce()) {
        SyncOnceResult.COMPLETED, SyncOnceResult.NOT_SIGNED_IN -> Result.success()
        SyncOnceResult.FAILED -> Result.retry()
    }
}
