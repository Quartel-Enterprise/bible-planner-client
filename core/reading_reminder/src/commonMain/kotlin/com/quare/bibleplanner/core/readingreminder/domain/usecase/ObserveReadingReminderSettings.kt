package com.quare.bibleplanner.core.readingreminder.domain.usecase

import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveReadingReminderSettings {
    operator fun invoke(): Flow<ReadingReminderSettingsModel>
}
