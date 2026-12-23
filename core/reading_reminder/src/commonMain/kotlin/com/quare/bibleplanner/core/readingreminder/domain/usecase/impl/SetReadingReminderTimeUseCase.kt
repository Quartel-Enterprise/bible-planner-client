package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SetReadingReminderTime
import kotlinx.datetime.LocalTime

internal class SetReadingReminderTimeUseCase(
    private val repository: ReadingReminderRepository,
    private val scheduler: ReadingReminderScheduler,
) : SetReadingReminderTime {
    override suspend fun invoke(time: LocalTime) {
        repository.setTime(time)
        scheduler.onSettingsChange()
    }
}
