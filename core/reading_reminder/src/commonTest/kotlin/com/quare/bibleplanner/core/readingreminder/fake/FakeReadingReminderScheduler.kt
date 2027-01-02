package com.quare.bibleplanner.core.readingreminder.fake

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import kotlinx.coroutines.flow.first

// Keeps the settings as they are stored after each change, which are the ones a real scheduler reads.
internal class FakeReadingReminderScheduler(
    private val repository: ReadingReminderRepository,
) : ReadingReminderScheduler {
    val snoozedLocations = mutableListOf<PlanDayLocationModel>()
    val scheduledSettings = mutableListOf<ReadingReminderSettingsModel>()

    override suspend fun changeSettings(change: suspend () -> Unit) {
        change()
        scheduledSettings += repository.observeSettings().first()
    }

    override suspend fun snooze(location: PlanDayLocationModel) {
        snoozedLocations += location
    }

    override suspend fun onAppOpen() {
        error("unused")
    }
}
