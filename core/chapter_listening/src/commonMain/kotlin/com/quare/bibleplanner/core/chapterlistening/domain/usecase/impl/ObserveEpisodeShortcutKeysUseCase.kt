package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveEpisodeShortcutKeys
import kotlinx.coroutines.flow.Flow

internal class ObserveEpisodeShortcutKeysUseCase(
    private val settingsRepository: ChapterListeningSettingsRepository,
) : ObserveEpisodeShortcutKeys {
    override fun invoke(): Flow<Map<String, List<String>>> = settingsRepository.observeEpisodeShortcutKeys()
}
