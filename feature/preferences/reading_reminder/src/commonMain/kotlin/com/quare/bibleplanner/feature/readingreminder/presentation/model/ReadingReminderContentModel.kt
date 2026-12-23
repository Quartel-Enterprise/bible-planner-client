package com.quare.bibleplanner.feature.readingreminder.presentation.model

import kotlinx.datetime.LocalTime

data class ReadingReminderContentModel(
    val isOn: Boolean,
    val time: LocalTime,
    val isBlockedBySystem: Boolean,
)
