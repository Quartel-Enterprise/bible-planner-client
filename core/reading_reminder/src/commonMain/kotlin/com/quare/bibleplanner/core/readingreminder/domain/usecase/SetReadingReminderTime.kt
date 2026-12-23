package com.quare.bibleplanner.core.readingreminder.domain.usecase

import kotlinx.datetime.LocalTime

fun interface SetReadingReminderTime {
    suspend operator fun invoke(time: LocalTime)
}
