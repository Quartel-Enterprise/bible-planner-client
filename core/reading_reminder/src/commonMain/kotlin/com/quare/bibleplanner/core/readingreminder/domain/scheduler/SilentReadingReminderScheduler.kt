package com.quare.bibleplanner.core.readingreminder.domain.scheduler

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel

// Why: the default of the platforms with no reminder; the ones that have it bind theirs over this one.
internal class SilentReadingReminderScheduler : ReadingReminderScheduler {
    override suspend fun changeSettings(change: suspend () -> Unit) {
        change()
    }

    override suspend fun onAppOpen() {}

    override suspend fun snooze(location: PlanDayLocationModel) {}
}
