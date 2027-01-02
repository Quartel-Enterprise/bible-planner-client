package com.quare.bibleplanner.widget

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

/*
 * Why: the app syncs only while it is open, and a day marked on the widget would wait for that to reach the person's
 * other devices. With nobody signed in the worker ends at once.
 */
internal class ScheduleWidgetSync(
    private val context: Context,
) {
    operator fun invoke() {
        WorkManager.getInstance(context).enqueueUniqueWork(
            uniqueWorkName = WORK_NAME,
            existingWorkPolicy = ExistingWorkPolicy.REPLACE,
            request = OneTimeWorkRequestBuilder<WidgetSyncWorker>()
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build(),
        )
    }

    private companion object {
        const val WORK_NAME = "widget_sync"
    }
}
