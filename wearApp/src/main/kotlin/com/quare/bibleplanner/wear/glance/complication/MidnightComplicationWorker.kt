package com.quare.bibleplanner.wear.glance.complication

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters

internal class MidnightComplicationWorker(
    context: Context,
    params: WorkerParameters,
) : Worker(context, params) {
    // Why: the update asked for here schedules the next midnight itself.
    override fun doWork(): Result {
        applicationContext.requestComplicationUpdates()
        return Result.success()
    }
}
