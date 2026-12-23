package com.quare.bibleplanner.wear.sync

import android.content.Context
import androidx.work.ExistingWorkPolicy
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleWatchSync

internal class ScheduleWearSync(
    private val context: Context,
) : ScheduleWatchSync {
    // Why: replacing the waiting work sends marks made one after the other in a single sync.
    override fun invoke() {
        context.enqueueWearSync(
            workName = WORK_NAME,
            policy = ExistingWorkPolicy.REPLACE,
        )
    }

    private companion object {
        const val WORK_NAME = "wear_sync"
    }
}
