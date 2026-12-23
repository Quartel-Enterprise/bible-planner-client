package com.quare.bibleplanner.core.readingreminder.domain.usecase

import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderModel

// Why: null when there is nothing to remind of: no plan day today, or today's reading is all marked.
fun interface GetTodayReadingReminder {
    suspend operator fun invoke(): ReadingReminderModel?
}
