package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeAutoPlayEnabled
import kotlinx.coroutines.flow.Flow

internal class ObserveEpisodeAutoPlayEnabledUseCase(
    private val settingsRepository: ChapterListeningSettingsRepository,
) : ObserveEpisodeAutoPlayEnabled {
    override fun invoke(): Flow<Boolean> = settingsRepository.observeEpisodeAutoPlayEnabled()
}
