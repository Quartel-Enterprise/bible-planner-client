package com.quare.bibleplanner.core.readingreminder.domain.model

import kotlinx.datetime.LocalTime

data class ReadingReminderSettingsModel(
    val isEnabled: Boolean,
    val time: LocalTime,
)
