package com.quare.bibleplanner.core.plan.domain.usecase

import com.quare.bibleplanner.core.model.plan.DayModel
import com.quare.bibleplanner.core.model.plan.PlanDayRef
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.PlanStatus
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.core.plan.domain.findTodayGlobalDayIndexOrNull
import com.quare.bibleplanner.core.plan.domain.getGlobalDayIndex
import com.quare.bibleplanner.core.plan.domain.readingStreak
import kotlinx.datetime.LocalDate

class ResolvePlanStatusUseCase : ResolvePlanStatus {
    override fun invoke(
        weeks: List<WeekPlanModel>,
        today: LocalDate,
    ): PlanStatus {
        val indexedDays = weeks.flatMap { week ->
            week.days.map { day ->
                IndexedDay(
                    day = day,
                    weekNumber = week.number,
                    globalIndex = getGlobalDayIndex(
                        weekNumber = week.number,
                        dayNumber = day.number,
                    ),
                )
            }
        }
        val nextDay = indexedDays.firstOrNull { !it.day.isRead }
        val todayGlobalIndex = weeks.findTodayGlobalDayIndexOrNull(today)
        val todayDay = indexedDays.firstOrNull { it.globalIndex == todayGlobalIndex }
        val readDays = indexedDays.count { it.day.isRead }
        val lastReadGlobalIndex = indexedDays
            .filter { it.day.isRead }
            .maxOfOrNull { it.globalIndex }
        val mode = resolveMode(
            nextDay = nextDay,
            todayGlobalIndex = todayGlobalIndex,
            readDays = readDays,
        )
        val streakDays = indexedDays.map { it.day }.readingStreak
        return PlanStatus(
            mode = mode,
            nextDay = nextDay?.toRef(),
            todayDay = todayDay?.toRef(),
            totalDays = indexedDays.size,
            readDays = readDays,
            streakDays = streakDays,
            shownStreakDays = if (mode == PlanMode.Done || mode == PlanMode.Behind) 0 else streakDays,
            daysAhead = getDiffOrZero(todayGlobalIndex, lastReadGlobalIndex),
            daysBehind = getDiffOrZero(
                todayGlobalIndex = todayGlobalIndex,
                otherGlobalIndex = nextDay?.globalIndex,
                reversed = true,
            ),
            daysSinceLastRead = getDiffOrZero(
                todayGlobalIndex = todayGlobalIndex,
                otherGlobalIndex = lastReadGlobalIndex,
                reversed = true,
            ).takeIf { it > 0 },
        )
    }

    private fun resolveMode(
        nextDay: IndexedDay?,
        todayGlobalIndex: Int?,
        readDays: Int,
    ): PlanMode = when {
        nextDay == null -> PlanMode.Done
        todayGlobalIndex == null -> if (readDays == 0) PlanMode.New else PlanMode.OnTrack
        nextDay.globalIndex < todayGlobalIndex -> PlanMode.Behind
        nextDay.globalIndex == todayGlobalIndex -> if (readDays == 0) PlanMode.New else PlanMode.OnTrack
        nextDay.globalIndex == todayGlobalIndex + 1 -> PlanMode.CaughtUp
        else -> PlanMode.Ahead
    }

    private fun getDiffOrZero(
        todayGlobalIndex: Int?,
        otherGlobalIndex: Int?,
        reversed: Boolean = false,
    ): Int {
        if (todayGlobalIndex == null || otherGlobalIndex == null) return 0
        val diff = if (reversed) todayGlobalIndex - otherGlobalIndex else otherGlobalIndex - todayGlobalIndex
        return diff.coerceAtLeast(0)
    }

    private fun IndexedDay.toRef(): PlanDayRef = PlanDayRef(
        weekNumber = weekNumber,
        dayNumber = day.number,
        globalIndex = globalIndex,
        passages = day.passages,
        plannedReadDate = day.plannedReadDate,
    )

    private class IndexedDay(
        val day: DayModel,
        val weekNumber: Int,
        val globalIndex: Int,
    )
}
