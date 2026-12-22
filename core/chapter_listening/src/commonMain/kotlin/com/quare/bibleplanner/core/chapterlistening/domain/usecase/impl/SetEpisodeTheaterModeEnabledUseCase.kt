package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeTheaterModeEnabled

internal class SetEpisodeTheaterModeEnabledUseCase(
    private val settingsRepository: ChapterListeningSettingsRepository,
) : SetEpisodeTheaterModeEnabled {
    override suspend fun invoke(isEnabled: Boolean) {
        settingsRepository.setEpisodeTheaterModeEnabled(isEnabled)
    }
}
