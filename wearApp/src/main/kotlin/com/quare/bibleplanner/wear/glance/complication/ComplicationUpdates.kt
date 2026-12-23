package com.quare.bibleplanner.wear.glance.complication

import android.content.ComponentName
import android.content.Context
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.quare.bibleplanner.wear.glance.getDurationUntilMidnight
import java.time.ZonedDateTime

private const val MIDNIGHT_WORK_NAME = "wear_midnight_complications"

internal fun Context.requestComplicationUpdates() {
    ComplicationDataSourceUpdateRequester
        .create(
            context = this,
            complicationDataSourceComponent = ComponentName(this, TodayComplicationService::class.java),
        ).requestUpdateAll()
}

/*
 * Why: a Tile says until when its drawing is good, and a complication can't, so it would show yesterday's reading for up
 * to an hour. Replacing the waiting work follows a change of time zone.
 */
internal fun Context.scheduleMidnightComplicationUpdate() {
    WorkManager.getInstance(this).enqueueUniqueWork(
        uniqueWorkName = MIDNIGHT_WORK_NAME,
        existingWorkPolicy = ExistingWorkPolicy.REPLACE,
        request = OneTimeWorkRequestBuilder<MidnightComplicationWorker>()
            .setInitialDelay(ZonedDateTime.now().getDurationUntilMidnight())
            .build(),
    )
}
