package com.quare.bibleplanner.wear.today

import android.content.res.Resources
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.R

internal fun WatchTodayUiState.Reading.toDayLabel(
    resources: Resources,
    hasBadge: Boolean,
): String = if (hasBadge) {
    resources.getString(R.string.wear_day_title, dayIndex)
} else {
    resources.getString(R.string.wear_day_of_total, dayIndex, totalDays)
}

// Why: offline, the note takes the line that says the reading is ahead of the plan. A first reading is on day 1 as it is.
internal fun WatchTodayUiState.Reading.toBadgeRes(): Int? = when {
    mode == PlanMode.Behind -> R.string.wear_overdue
    mode == PlanMode.Ahead && queuedMarks != null -> R.string.wear_ahead
    else -> null
}
