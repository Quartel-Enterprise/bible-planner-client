package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeAutoPlayEnabled

internal class SetEpisodeAutoPlayEnabledUseCase(
    private val settingsRepository: ChapterListeningSettingsRepository,
) : SetEpisodeAutoPlayEnabled {
    override suspend fun invoke(isEnabled: Boolean) {
        settingsRepository.setEpisodeAutoPlayEnabled(isEnabled)
    }
}
