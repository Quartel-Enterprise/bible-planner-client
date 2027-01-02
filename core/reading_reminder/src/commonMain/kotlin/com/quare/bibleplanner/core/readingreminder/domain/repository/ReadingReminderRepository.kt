package com.quare.bibleplanner.core.readingreminder.domain.repository

import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime

interface ReadingReminderRepository {
    fun observeSettings(): Flow<ReadingReminderSettingsModel>

    suspend fun setEnabled(isEnabled: Boolean)

    suspend fun setTime(time: LocalTime)

    // Why: the last date whose reminder was settled, shown or not needed.
    suspend fun getSettledDate(): LocalDate?

    suspend fun setSettledDate(date: LocalDate)

    // Why: when the person last touched the settings, by the clock on the wall, which is what they chose the hour by.
    suspend fun getChangedAt(): LocalDateTime?

    suspend fun setChangedAt(dateTime: LocalDateTime)

    // Why: when the reminder the person put off comes back, by the clock on the wall too; null with none put off.
    suspend fun getSnoozedUntil(): LocalDateTime?

    suspend fun setSnoozedUntil(dateTime: LocalDateTime?)
}
