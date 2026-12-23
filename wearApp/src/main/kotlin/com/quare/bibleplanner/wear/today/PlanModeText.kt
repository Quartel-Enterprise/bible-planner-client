package com.quare.bibleplanner.wear.today

import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.wear.R

internal fun PlanMode.toKickerRes(): Int = when (this) {
    PlanMode.New -> R.string.wear_kicker_new
    PlanMode.Behind -> R.string.wear_kicker_behind
    PlanMode.CaughtUp -> R.string.wear_kicker_caught_up
    PlanMode.Ahead -> R.string.wear_kicker_ahead
    PlanMode.OnTrack, PlanMode.Done -> R.string.wear_kicker_today
}

internal fun PlanMode.toNextDayRes(): Int = if (this == PlanMode.CaughtUp) {
    R.string.wear_tomorrow_day
} else {
    R.string.wear_next_day
}
