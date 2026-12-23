package com.quare.bibleplanner.wear.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync

internal class ScheduleWearSync(
    private val context: Context,
) : ScheduleWatchSync {
    // Why: replacing the waiting work sends marks made one after the other in a single sync.
    override fun invoke() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName = WORK_NAME,
            existingWorkPolicy = ExistingWorkPolicy.REPLACE,
            request = OneTimeWorkRequestBuilder<WearSyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build(),
        )
    }

    private companion object {
        const val WORK_NAME = "wear_sync"
    }
}
