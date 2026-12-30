package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.OwnReadingMarks
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.toAnalyticsValue
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.readingreminder.domain.usecase.MarkReminderDayRead

/*
 * Why: the notification can outlive the day's state (the reading marked in the app, or on another device), so its
 * button always leaves the day read and never flips it back.
 */
internal class MarkReminderDayReadUseCase(
    private val updateDayReadStatus: UpdateDayReadStatusUseCase,
    private val ownReadingMarks: OwnReadingMarks,
    private val trackEvent: TrackEvent,
) : MarkReminderDayRead {
    override suspend fun invoke(location: PlanDayLocationModel) {
        trackEvent(
            name = AnalyticsEventNames.DAY_READ_TOGGLED,
            params = mapOf(
                AnalyticsParams.PLAN_TYPE to location.readingPlanType.toAnalyticsValue(),
                AnalyticsParams.WEEK_NUMBER to location.weekNumber,
                AnalyticsParams.DAY_NUMBER to location.dayNumber,
                AnalyticsParams.IS_READ to true,
                AnalyticsParams.SOURCE to SOURCE_READING_REMINDER,
            ),
        )
        ownReadingMarks.markOutsideApp {
            updateDayReadStatus(
                weekNumber = location.weekNumber,
                dayNumber = location.dayNumber,
                isRead = true,
                readingPlanType = location.readingPlanType,
            )
        }
    }

    private companion object {
        const val SOURCE_READING_REMINDER = "reading_reminder"
    }
}
