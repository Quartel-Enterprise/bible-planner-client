package com.quare.bibleplanner.wear.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

private const val WORK_NAME = "wear_sync"

internal fun Context.enqueueWearSync(policy: ExistingWorkPolicy) {
    WorkManager.getInstance(this).enqueueUniqueWork(
        uniqueWorkName = WORK_NAME,
        existingWorkPolicy = policy,
        request = OneTimeWorkRequestBuilder<WearSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build(),
    )
}
