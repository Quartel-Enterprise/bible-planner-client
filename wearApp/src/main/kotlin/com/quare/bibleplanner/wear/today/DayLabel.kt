package com.quare.bibleplanner.wear.today

import android.content.res.Resources
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.R

internal fun WatchTodayUiState.Reading.toDayLabel(resources: Resources): String = if (mode == PlanMode.Behind) {
    resources.getString(R.string.wear_day_title, dayIndex)
} else {
    resources.getString(R.string.wear_day_of_total, dayIndex, totalDays)
}
