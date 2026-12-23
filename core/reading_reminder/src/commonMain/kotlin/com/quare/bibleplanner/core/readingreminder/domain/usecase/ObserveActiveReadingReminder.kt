package com.quare.bibleplanner.core.readingreminder.domain.usecase

import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import kotlinx.coroutines.flow.Flow

// Why: a reminder left on reminds of nothing while the system blocks the notifications, so this reports it off.
fun interface ObserveActiveReadingReminder {
    operator fun invoke(): Flow<ReadingReminderSettingsModel>
}
