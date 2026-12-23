package com.quare.bibleplanner.wear.sync

import android.content.Context
import androidx.work.ExistingWorkPolicy
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleStaleWatchSync

internal class ScheduleStaleWearSync(
    private val context: Context,
) : ScheduleStaleWatchSync {
    override fun invoke() {
        context.enqueueWearSync(
            workName = WORK_NAME,
            policy = ExistingWorkPolicy.KEEP,
        )
    }

    private companion object {
        const val WORK_NAME = "wear_stale_sync"
    }
}
