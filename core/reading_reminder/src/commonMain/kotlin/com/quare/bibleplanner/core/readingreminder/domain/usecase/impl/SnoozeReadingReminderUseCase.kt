package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SnoozeReadingReminder

internal class SnoozeReadingReminderUseCase(
    private val scheduler: ReadingReminderScheduler,
    private val trackEvent: TrackEvent,
) : SnoozeReadingReminder {
    override suspend fun invoke(location: PlanDayLocationModel) {
        trackEvent(
            name = AnalyticsEventNames.READING_REMINDER_SNOOZED,
            params = emptyMap(),
        )
        scheduler.snooze(location)
    }
}
