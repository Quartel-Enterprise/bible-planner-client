package com.quare.bibleplanner.core.readingreminder.domain.model

import kotlinx.datetime.LocalDateTime

data class SnoozedReadingReminderModel(
    val until: LocalDateTime,
    val reminder: ReadingReminderModel,
)
