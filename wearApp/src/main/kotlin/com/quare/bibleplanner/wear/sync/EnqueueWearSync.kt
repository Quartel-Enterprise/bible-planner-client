package com.quare.bibleplanner.wear.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

internal fun Context.enqueueWearSync(
    workName: String,
    policy: ExistingWorkPolicy,
) {
    WorkManager.getInstance(this).enqueueUniqueWork(
        uniqueWorkName = workName,
        existingWorkPolicy = policy,
        request = OneTimeWorkRequestBuilder<WearSyncWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build(),
    )
}
