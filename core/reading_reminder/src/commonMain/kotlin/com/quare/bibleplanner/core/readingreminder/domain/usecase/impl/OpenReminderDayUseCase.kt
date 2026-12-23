package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.model.reference.toReadNavRoute
import com.quare.bibleplanner.core.books.domain.usecase.ResolveResumeReadTarget
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.usecase.GetScheduledDay
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.readingreminder.domain.usecase.OpenReminderDay

/*
 * Why: the chapter is found when the notification is tapped, not when it is posted: part of the day may have been
 * read in between.
 */
internal class OpenReminderDayUseCase(
    private val getScheduledDay: GetScheduledDay,
    private val resolveResumeReadTarget: ResolveResumeReadTarget,
    private val navigator: Navigator,
    private val trackEvent: TrackEvent,
) : OpenReminderDay {
    override suspend fun invoke(location: PlanDayLocationModel) {
        trackEvent(
            name = AnalyticsEventNames.NOTIFICATION_OPENED,
            params = mapOf(AnalyticsParams.TYPE to TYPE_READING_REMINDER),
        )
        val day = getScheduledDay(
            weekNumber = location.weekNumber,
            dayNumber = location.dayNumber,
            readingPlanType = location.readingPlanType,
        ) ?: return
        resolveResumeReadTarget(day.passages).getOrNull()?.let { target ->
            navigator.navigateOrPopTo(target.toReadNavRoute())
        }
    }

    private companion object {
        const val TYPE_READING_REMINDER = "reading_reminder"
    }
}
