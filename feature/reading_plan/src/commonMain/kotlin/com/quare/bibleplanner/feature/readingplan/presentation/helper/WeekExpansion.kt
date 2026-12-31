package com.quare.bibleplanner.feature.readingplan.presentation.helper

import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.model.plan.WeekPlanModel
import com.quare.bibleplanner.feature.readingplan.domain.usecase.FindFirstWeekWithUnreadBook

internal class WeekExpansion(
    private val findFirstWeekWithUnreadBook: FindFirstWeekWithUnreadBook,
) {
    val expandedWeeks: Set<Int>
        field = mutableSetOf<Int>()

    private var lastPlan: ReadingPlanType? = null
    private var lastReadDayCount = 0

    fun onWeeksChange(
        plan: ReadingPlanType,
        storedWeeks: List<WeekPlanModel>,
        shownWeeks: List<WeekPlanModel>,
        isUnmarking: Boolean,
    ): Int? {
        val readDayCount = storedWeeks.sumOf { week -> week.days.count { it.isRead } }
        val isFirstLoad = lastPlan == null
        /*
         * Why: the read days of two plans say nothing about a reset, so switching plans must not look like one. Neither
         * must the user unmarking the last read day in the plan.
         */
        val wasReset = lastPlan == plan && lastReadDayCount > 0 && readDayCount == 0 && !isUnmarking
        lastPlan = plan
        lastReadDayCount = readDayCount
        if (!isFirstLoad && !wasReset) return null
        val weekToResume = findFirstWeekWithUnreadBook(shownWeeks)
        expandOnly(weekToResume)
        // Why: the returned week is the one to scroll to, and only the first load moves the list by itself.
        return weekToResume.takeIf { isFirstLoad }
    }

    fun toggle(weekNumber: Int) {
        if (!expandedWeeks.remove(weekNumber)) {
            expandedWeeks.add(weekNumber)
        }
    }

    fun expand(weekNumber: Int) {
        expandedWeeks.add(weekNumber)
    }

    fun expandOnly(weekNumber: Int?) {
        expandedWeeks.clear()
        weekNumber?.let(expandedWeeks::add)
    }
}
