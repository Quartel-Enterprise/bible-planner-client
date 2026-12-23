package com.quare.bibleplanner.core.readingreminder.domain.model

import kotlinx.datetime.LocalDate

data class PlannedReadingReminderModel(
    val date: LocalDate,
    val reminder: ReadingReminderModel,
)
