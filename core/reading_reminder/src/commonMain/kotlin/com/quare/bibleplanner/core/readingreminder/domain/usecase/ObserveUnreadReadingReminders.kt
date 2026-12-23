package com.quare.bibleplanner.core.readingreminder.domain.usecase

import com.quare.bibleplanner.core.readingreminder.domain.model.PlannedReadingReminderModel
import kotlinx.coroutines.flow.Flow

fun interface ObserveUnreadReadingReminders {
    operator fun invoke(): Flow<List<PlannedReadingReminderModel>>
}
