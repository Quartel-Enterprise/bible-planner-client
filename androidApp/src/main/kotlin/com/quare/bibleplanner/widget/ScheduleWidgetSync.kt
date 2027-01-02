package com.quare.bibleplanner.widget

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import co.touchlab.kermit.Logger

/*
 * Why: the app syncs only while it is open, and a day marked on the widget would wait for that to reach the person's
 * other devices. With nobody signed in the worker ends at once.
 */
internal class ScheduleWidgetSync(
    private val context: Context,
) {
    operator fun invoke() {
        // Why: WorkManager fails to start on some modified systems, and the mark then goes up when the app opens.
        runCatching { enqueueSync() }
            .onFailure { throwable -> Logger.e(throwable) { "Failed to schedule the sync of the widget's mark" } }
    }

    /*
     * Why: replacing sends marks made one after the other in a single sync, and doesn't wait for the backoff of one that
     * failed. A running sync cut short loses nothing: what the server didn't confirm stays pending for this one.
     */
    private fun enqueueSync() {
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
