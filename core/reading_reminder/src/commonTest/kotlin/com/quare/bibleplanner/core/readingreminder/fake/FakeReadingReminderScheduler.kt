package com.quare.bibleplanner.core.readingreminder.fake

import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import kotlinx.coroutines.flow.first

// Keeps the settings as they are stored when it is told of a change, which are the ones a real scheduler reads.
internal class FakeReadingReminderScheduler(
    private val repository: ReadingReminderRepository,
) : ReadingReminderScheduler {
    val scheduledSettings = mutableListOf<ReadingReminderSettingsModel>()

    override suspend fun onSettingsChange() {
        scheduledSettings += repository.observeSettings().first()
    }

    override suspend fun onAppOpen() {
        error("unused")
    }
}
