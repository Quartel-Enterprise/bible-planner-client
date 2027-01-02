package com.quare.bibleplanner.core.todayreading.domain.model

// Why: what the widget showed when it was tapped, which the analytics keep.
enum class TodayReadingState(
    val analyticsValue: String,
) {
    DUE("due"),
    LATE("late"),
    UP_TO_DATE("up_to_date"),
    PLAN_DONE("plan_done"),
}
