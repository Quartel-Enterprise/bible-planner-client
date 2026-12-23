package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SetReadingReminderTime
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalTime

internal class SetReadingReminderTimeUseCase(
    private val repository: ReadingReminderRepository,
    private val scheduler: ReadingReminderScheduler,
) : SetReadingReminderTime {
    override suspend fun invoke(time: LocalTime) {
        // Why: the iPhone's sheet has no confirm button, so it saves the time on the wheel as it closes.
        withContext(NonCancellable) {
            repository.setTime(time)
            scheduler.onSettingsChange()
        }
    }
}
