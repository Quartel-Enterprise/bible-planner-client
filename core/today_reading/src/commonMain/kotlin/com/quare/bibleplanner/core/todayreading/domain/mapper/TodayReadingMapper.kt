package com.quare.bibleplanner.core.todayreading.domain.mapper

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.todayreading.domain.model.SelectedPlanModel
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel

fun SelectedPlanModel.toTodayReading(): TodayReadingModel {
    val nextDay = status.nextDay ?: return TodayReadingModel.PlanDone(totalDays = status.totalDays)
    val location = nextDay.toLocation(readingPlanType)
    return if (status.mode == PlanMode.CaughtUp || status.mode == PlanMode.Ahead) {
        TodayReadingModel.UpToDate(
            mode = status.mode,
            nextDay = location,
            nextDayIndex = nextDay.globalIndex,
            totalDays = status.totalDays,
            nextPassages = nextDay.passages,
            streakDays = status.shownStreakDays,
        )
    } else {
        TodayReadingModel.Due(
            mode = status.mode,
            day = location,
            dayIndex = nextDay.globalIndex,
            totalDays = status.totalDays,
            passages = nextDay.passages,
            streakDays = status.shownStreakDays,
        )
    }
}

private fun PlanDayRef.toLocation(readingPlanType: ReadingPlanType): PlanDayLocationModel = PlanDayLocationModel(
    weekNumber = weekNumber,
    dayNumber = dayNumber,
    readingPlanType = readingPlanType,
)
