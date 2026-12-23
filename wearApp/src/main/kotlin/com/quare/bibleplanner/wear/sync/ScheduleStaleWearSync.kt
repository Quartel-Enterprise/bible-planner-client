package com.quare.bibleplanner.wear.sync

import android.content.Context
import androidx.work.ExistingWorkPolicy
import com.quare.bibleplanner.core.watch.domain.usecase.ScheduleStaleWatchSync

internal class ScheduleStaleWearSync(
    private val context: Context,
) : ScheduleStaleWatchSync {
    // Why: a sync already waiting or running, such as the one of a mark, brings the same data.
    override fun invoke() {
        context.enqueueWearSync(ExistingWorkPolicy.KEEP)
    }
}
