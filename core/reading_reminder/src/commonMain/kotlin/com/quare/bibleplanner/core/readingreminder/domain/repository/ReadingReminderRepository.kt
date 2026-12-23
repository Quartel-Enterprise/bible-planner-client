package com.quare.bibleplanner.core.readingreminder.domain.repository

import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

interface ReadingReminderRepository {
    fun observeSettings(): Flow<ReadingReminderSettingsModel>

    suspend fun setEnabled(isEnabled: Boolean)

    suspend fun setTime(time: LocalTime)

    suspend fun getNextDate(): LocalDate?

    suspend fun setNextDate(date: LocalDate?)
}
