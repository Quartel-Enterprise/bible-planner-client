package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SetReadingReminderEnabled

internal class SetReadingReminderEnabledUseCase(
    private val repository: ReadingReminderRepository,
    private val scheduler: ReadingReminderScheduler,
) : SetReadingReminderEnabled {
    override suspend fun invoke(isEnabled: Boolean) {
        repository.setEnabled(isEnabled)
        scheduler.onSettingsChange()
    }
}
