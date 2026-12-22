package com.quare.bibleplanner.core.chapterlistening.domain.controller

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningSettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal class FakeSettingsRepository(
    initial: ChapterListeningSettingsModel,
) : ChapterListeningSettingsRepository {
    val settings = MutableStateFlow(initial)
    val isEpisodeAutoPlayEnabled = MutableStateFlow(true)
    val isEpisodeTheaterModeEnabled = MutableStateFlow(false)
    val episodeShortcutKeys = MutableStateFlow(emptyMap<String, List<String>>())

    override fun observe(): Flow<ChapterListeningSettingsModel> = settings

    override suspend fun setSpeed(speed: Float) {
        settings.update { it.copy(speed = speed) }
    }

    override suspend fun setAutoNextEnabled(isEnabled: Boolean) {
        settings.update { it.copy(isAutoNextEnabled = isEnabled) }
    }

    override suspend fun setWordHighlightEnabled(isEnabled: Boolean) {
        settings.update { it.copy(isWordHighlightEnabled = isEnabled) }
    }

    override fun observeEpisodeAutoPlayEnabled(): Flow<Boolean> = isEpisodeAutoPlayEnabled

    override suspend fun setEpisodeAutoPlayEnabled(isEnabled: Boolean) {
        isEpisodeAutoPlayEnabled.value = isEnabled
    }

    override fun observeEpisodeTheaterModeEnabled(): Flow<Boolean> = isEpisodeTheaterModeEnabled

    override suspend fun setEpisodeTheaterModeEnabled(isEnabled: Boolean) {
        isEpisodeTheaterModeEnabled.value = isEnabled
    }

    override fun observeEpisodeShortcutKeys(): Flow<Map<String, List<String>>> = episodeShortcutKeys

    override suspend fun setEpisodeShortcutKeys(keys: Map<String, List<String>>) {
        episodeShortcutKeys.value = keys
    }
}
