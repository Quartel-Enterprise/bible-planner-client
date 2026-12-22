package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningSettingsRepository
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.SetEpisodeShortcutKeys

internal class SetEpisodeShortcutKeysUseCase(
    private val settingsRepository: ChapterListeningSettingsRepository,
) : SetEpisodeShortcutKeys {
    override suspend fun invoke(keys: Map<String, List<String>>) {
        settingsRepository.setEpisodeShortcutKeys(keys)
    }
}
