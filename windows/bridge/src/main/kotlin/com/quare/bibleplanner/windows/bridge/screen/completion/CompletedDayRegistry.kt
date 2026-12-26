package com.quare.bibleplanner.windows.bridge.screen.completion

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

/*
 * Why: the reader's banner has no route, so C# opens its screen by the number the reader's state gave the day, as it does
 * with an entry of the back stack.
 */
internal class CompletedDayRegistry {
    private val days = mutableListOf<PlanDayLocationModel>()

    fun getId(day: PlanDayLocationModel): Int {
        if (day !in days) days += day
        return days.indexOf(day)
    }

    fun requireDay(id: Int?): PlanDayLocationModel = requireNotNull(id?.let(days::getOrNull)) {
        "The day $id was never completed"
    }
}
