package com.quare.bibleplanner.wear.glance.tile

import android.content.res.Resources
import com.quare.bibleplanner.core.books.util.toReadingLabel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlanceUiState
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.today.toKickerRes
import com.quare.bibleplanner.wear.today.toNextDayRes

internal fun WatchGlanceUiState.toTileContent(resources: Resources): TodayTileContent = when (this) {
    WatchGlanceUiState.NotConnected -> TodayTileContent(
        title = resources.getString(R.string.app_name),
        headline = resources.getString(R.string.wear_connect_account),
        details = listOf(resources.getString(R.string.wear_connect_account_note)),
        buttonText = resources.getString(R.string.wear_connect),
        isMainAction = true,
        dayToMark = null,
    )

    is WatchGlanceUiState.Connected -> today.toTileContent(resources)
}

private fun WatchTodayUiState.toTileContent(resources: Resources): TodayTileContent = when (this) {
    is WatchTodayUiState.Reading -> TodayTileContent(
        title = resources.getString(mode.toKickerRes()),
        headline = passages.toReadingLabel(),
        details = if (mode == PlanMode.Behind) {
            listOf(
                "${resources.getString(
                    R.string.wear_day_title,
                    dayIndex,
                )} · ${resources.getString(R.string.wear_overdue)}",
            )
        } else {
            listOf(resources.getString(R.string.wear_day_of_total, dayIndex, totalDays)) +
                resources.toStreak(streakDays)
        },
        buttonText = resources.getString(R.string.wear_mark_as_read),
        isMainAction = true,
        dayToMark = day,
    )

    is WatchTodayUiState.UpToDate -> TodayTileContent(
        title = resources.getString(mode.toKickerRes()),
        headline = resources.getString(mode.toNextDayRes(), nextDayIndex),
        details = listOf(nextPassages.toReadingLabel()) + resources.toStreak(streakDays),
        buttonText = resources.getString(R.string.wear_open),
        isMainAction = false,
        dayToMark = null,
    )

    is WatchTodayUiState.PlanDone -> TodayTileContent(
        title = resources.getString(R.string.app_name),
        headline = resources.getString(R.string.wear_plan_done_title),
        details = listOf(resources.getString(R.string.wear_plan_done_days, totalDays, totalDays)),
        buttonText = resources.getString(R.string.wear_open),
        isMainAction = false,
        dayToMark = null,
    )

    WatchTodayUiState.Loading -> error("A glance is only drawn from a loaded plan")
}

private fun Resources.toStreak(days: Int): List<String> = if (days > 0) {
    listOf(getQuantityString(R.plurals.wear_streak_days, days, days))
} else {
    emptyList()
}
