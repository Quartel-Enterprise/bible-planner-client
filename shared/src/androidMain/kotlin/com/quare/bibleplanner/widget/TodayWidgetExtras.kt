package com.quare.bibleplanner.widget

import android.content.Intent
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState
import com.quare.bibleplanner.notification.getPlanDayOrNull
import com.quare.bibleplanner.notification.withPlanDay

private const val EXTRAS_OWNER = "today_widget"
private const val EXTRA_READING_STATE = "${EXTRAS_OWNER}_reading_state"

// Why: what the widget showed goes in the tap, since the reading may have changed before the app opens.
fun Intent.withTodayWidgetClick(
    state: TodayReadingState,
    day: PlanDayLocationModel?,
): Intent = apply {
    putExtra(EXTRA_READING_STATE, state.name)
    day?.let { location ->
        withPlanDay(
            owner = EXTRAS_OWNER,
            day = location,
        )
    }
}

fun Intent.getTodayWidgetStateOrNull(): TodayReadingState? {
    val stateName = getStringExtra(EXTRA_READING_STATE)
    return TodayReadingState.entries.find { state -> state.name == stateName }
}

fun Intent.getTodayWidgetDayOrNull(): PlanDayLocationModel? = getPlanDayOrNull(EXTRAS_OWNER)
