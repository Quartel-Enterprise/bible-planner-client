package com.quare.bibleplanner.core.todayreading.domain.usecase.impl

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState
import com.quare.bibleplanner.core.todayreading.domain.usecase.OpenDayToRead
import com.quare.bibleplanner.core.todayreading.domain.usecase.OpenTodayWidget

internal class OpenTodayWidgetUseCase(
    private val openDayToRead: OpenDayToRead,
    private val trackEvent: TrackEvent,
) : OpenTodayWidget {
    override suspend fun invoke(
        state: TodayReadingState,
        day: PlanDayLocationModel?,
    ) {
        trackEvent(
            name = AnalyticsEventNames.TODAY_WIDGET_CLICKED,
            params = mapOf(AnalyticsParams.READING_STATE to state.analyticsValue),
        )
        day?.let { dayToRead -> openDayToRead(dayToRead) }
    }
}
