package com.quare.bibleplanner.core.readingreminder.domain.scheduler

// Why: the default of the platforms with no reminder; the ones that have it bind theirs over this one.
internal class SilentReadingReminderScheduler : ReadingReminderScheduler {
    override suspend fun changeSettings(change: suspend () -> Unit) {
        change()
    }

    override suspend fun onAppOpen() {}
}
