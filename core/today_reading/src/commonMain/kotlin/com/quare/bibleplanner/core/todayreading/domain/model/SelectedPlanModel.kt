package com.quare.bibleplanner.core.todayreading.domain.model

import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel

data class SelectedPlanModel(
    val readingPlanType: ReadingPlanType,
    val weeks: List<WeekPlanModel>,
    val status: PlanStatus,
) {
    // Why: the selected plan can change, here or on another device, while a day of the previous one is open.
    fun findDay(day: PlanDayLocationModel): DayModel? = weeks
        .takeIf { day.readingPlanType == readingPlanType }
        ?.find { week -> week.number == day.weekNumber }
        ?.days
        ?.find { planDay -> planDay.number == day.dayNumber }
}
