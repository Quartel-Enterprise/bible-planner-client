package com.quare.bibleplanner.core.readingreminder.domain.scheduler

// Why: the one alarm the reminder keeps; setting it replaces the one before.
interface ReadingReminderAlarm {
    fun set(triggerAtMillis: Long)

    fun cancel()
}
