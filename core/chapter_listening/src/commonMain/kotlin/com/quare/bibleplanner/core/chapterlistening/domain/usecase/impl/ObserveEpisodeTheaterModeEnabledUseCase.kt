package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeTheaterModeEnabled
import kotlinx.coroutines.flow.Flow

internal class ObserveEpisodeTheaterModeEnabledUseCase(
    private val settingsRepository: ChapterListeningSettingsRepository,
) : ObserveEpisodeTheaterModeEnabled {
    override fun invoke(): Flow<Boolean> = settingsRepository.observeEpisodeTheaterModeEnabled()
}
