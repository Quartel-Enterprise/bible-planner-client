package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.books.domain.OwnReadingMarks
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.plan.domain.usecase.UpdateDayReadStatusUseCase
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.toAnalyticsValue
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.todayreading.domain.mapper.toTodayReading
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingModel
import com.quare.bibleplanner.core.todayreading.domain.usecase.MarkDueDayRead
import com.quare.bibleplanner.core.todayreading.domain.usecase.ObserveSelectedPlan
import kotlinx.coroutines.flow.first

/*
 * Why: the day drawn outside the app may be old by the time it is tapped (another device read it), and then there is
 * nothing to do. Of two quick taps, the second finds the day read by the first and counts as no mark.
 */
class MarkDueDayReadUseCase(
    private val observeSelectedPlan: ObserveSelectedPlan,
    private val updateDayReadStatus: UpdateDayReadStatusUseCase,
    private val ownReadingMarks: OwnReadingMarks,
    private val trackEvent: TrackEvent,
) : MarkDueDayRead {
    override suspend fun invoke(
        day: PlanDayLocationModel,
        source: String,
    ): Boolean {
        val isMarked = isDue(day) && updateAsRead(day)
        if (isMarked) {
            trackMark(
                day = day,
                source = source,
            )
        }
        return isMarked
    }

    private suspend fun isDue(day: PlanDayLocationModel): Boolean {
        val reading = observeSelectedPlan().first().toTodayReading()
        return (reading as? TodayReadingModel.Due)?.day == day
    }

    private suspend fun updateAsRead(day: PlanDayLocationModel): Boolean {
        var isMarked = false
        ownReadingMarks.markOutsideApp {
            isMarked = updateDayReadStatus(
                weekNumber = day.weekNumber,
                dayNumber = day.dayNumber,
                isRead = true,
                readingPlanType = day.readingPlanType,
            )
        }
        return isMarked
    }

    private fun trackMark(
        day: PlanDayLocationModel,
        source: String,
    ) {
        trackEvent(
            name = AnalyticsEventNames.DAY_READ_TOGGLED,
            params = mapOf(
                AnalyticsParams.PLAN_TYPE to day.readingPlanType.toAnalyticsValue(),
                AnalyticsParams.WEEK_NUMBER to day.weekNumber,
                AnalyticsParams.DAY_NUMBER to day.dayNumber,
                AnalyticsParams.IS_READ to true,
                AnalyticsParams.SOURCE to source,
            ),
        )
    }
}
