package com.quare.bibleplanner.core.readingreminder.domain.usecase.impl

import com.quare.bibleplanner.core.readingreminder.domain.model.ReadingReminderSettingsModel
import com.quare.bibleplanner.core.readingreminder.domain.repository.ReadingReminderRepository
import com.quare.bibleplanner.core.readingreminder.domain.usecase.ObserveReadingReminderSettings
import kotlinx.coroutines.flow.Flow

internal class ObserveReadingReminderSettingsUseCase(
    private val repository: ReadingReminderRepository,
) : ObserveReadingReminderSettings {
    override fun invoke(): Flow<ReadingReminderSettingsModel> = repository.observeSettings()
}
