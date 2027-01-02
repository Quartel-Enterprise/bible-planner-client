package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.model.reference.toReadNavRoute
import com.quare.bibleplanner.core.books.domain.usecase.ResolveResumeReadTarget
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.usecase.GetScheduledDay
import com.quare.bibleplanner.core.todayreading.domain.usecase.OpenDayToRead

/*
 * Why: the chapter is found when the notification or the widget is tapped, not when it is drawn: part of the day may
 * have been read in between.
 */
internal class OpenDayToReadUseCase(
    private val getScheduledDay: GetScheduledDay,
    private val resolveResumeReadTarget: ResolveResumeReadTarget,
    private val navigator: Navigator,
) : OpenDayToRead {
    override suspend fun invoke(day: PlanDayLocationModel) {
        val scheduledDay = getScheduledDay(
            weekNumber = day.weekNumber,
            dayNumber = day.dayNumber,
            readingPlanType = day.readingPlanType,
        ) ?: return
        resolveResumeReadTarget(scheduledDay.passages).getOrNull()?.let { target ->
            navigator.navigateOrPopTo(target.toReadNavRoute())
        }
    }
}
