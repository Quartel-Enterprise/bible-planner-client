package com.quare.bibleplanner.wear.glance.complication

import android.content.res.Resources
import com.quare.bibleplanner.core.books.util.toReadingLabel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlanceUiState
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.R

private const val DONE_MARK = "✓"

// Why: null without an account, where a complication shows only the app's icon.
internal fun WatchGlanceUiState.toComplicationContentOrNull(resources: Resources): TodayComplicationContent? =
    when (this) {
        WatchGlanceUiState.NotConnected -> null
        is WatchGlanceUiState.Connected -> today.toComplicationContentOrNull(resources)
    }

private fun WatchTodayUiState.toComplicationContentOrNull(resources: Resources): TodayComplicationContent? =
    when (this) {
        WatchTodayUiState.Loading -> null

        is WatchTodayUiState.Reading -> TodayComplicationContent(
            shortText = dayIndex.toString(),
            longText = "${passages.toReadingLabel()} · ${resources.getString(R.string.wear_day_title, dayIndex)}",
        )

        is WatchTodayUiState.UpToDate -> TodayComplicationContent(
            shortText = DONE_MARK,
            longText = resources.getString(
                if (mode == PlanMode.CaughtUp) {
                    R.string.wear_complication_up_to_date_tomorrow
                } else {
                    R.string.wear_complication_up_to_date_next
                },
                nextDayIndex,
            ),
        )

        is WatchTodayUiState.PlanDone -> TodayComplicationContent(
            shortText = DONE_MARK,
            longText = resources.getString(R.string.wear_plan_done_title),
        )
    }
