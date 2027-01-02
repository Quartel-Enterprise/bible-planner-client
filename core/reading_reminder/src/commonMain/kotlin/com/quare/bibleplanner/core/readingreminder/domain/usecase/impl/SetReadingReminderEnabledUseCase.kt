package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import com.quare.bibleplanner.core.readingreminder.domain.scheduler.ReadingReminderScheduler
import com.quare.bibleplanner.core.readingreminder.domain.usecase.SetReadingReminderEnabled
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

internal class SetReadingReminderEnabledUseCase(
    private val repository: ReadingReminderRepository,
    private val scheduler: ReadingReminderScheduler,
) : SetReadingReminderEnabled {
    override suspend fun invoke(isEnabled: Boolean) {
        // Why: a sheet closed right after a change would cancel it halfway, stored and not scheduled.
        withContext(NonCancellable) {
            scheduler.changeSettings {
                repository.setEnabled(isEnabled)
                // Why: turned off and on again within the hour, what was put off before doesn't come back.
                if (!isEnabled) repository.setSnoozedUntil(null)
            }
        }
    }
}
