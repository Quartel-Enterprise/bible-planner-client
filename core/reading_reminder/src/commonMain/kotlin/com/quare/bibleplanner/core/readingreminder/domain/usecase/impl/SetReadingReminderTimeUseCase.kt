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
        // Why: a sheet closed right after a change would cancel it halfway, stored and not scheduled.
        withContext(NonCancellable) {
            scheduler.changeSettings { repository.setTime(time) }
        }
    }
}
