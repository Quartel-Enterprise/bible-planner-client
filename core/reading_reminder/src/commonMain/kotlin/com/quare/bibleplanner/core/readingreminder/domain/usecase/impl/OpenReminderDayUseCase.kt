package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.readingreminder.domain.usecase.OpenReminderDay
import com.quare.bibleplanner.core.todayreading.domain.usecase.OpenDayToRead

internal class OpenReminderDayUseCase(
    private val openDayToRead: OpenDayToRead,
    private val trackEvent: TrackEvent,
) : OpenReminderDay {
    override suspend fun invoke(location: PlanDayLocationModel) {
        trackEvent(
            name = AnalyticsEventNames.NOTIFICATION_OPENED,
            params = mapOf(AnalyticsParams.TYPE to TYPE_READING_REMINDER),
        )
        openDayToRead(location)
    }

    private companion object {
        const val TYPE_READING_REMINDER = "reading_reminder"
    }
}
