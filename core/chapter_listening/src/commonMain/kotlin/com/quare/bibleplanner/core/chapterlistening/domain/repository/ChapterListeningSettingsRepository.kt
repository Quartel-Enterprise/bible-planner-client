package com.quare.bibleplanner.core.chapterlistening.domain.repository

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import kotlinx.coroutines.flow.Flow

interface ChapterListeningSettingsRepository {
    fun observe(): Flow<ChapterListeningSettingsModel>

    suspend fun setSpeed(speed: Float)

    suspend fun setAutoNextEnabled(isEnabled: Boolean)

    suspend fun setWordHighlightEnabled(isEnabled: Boolean)

    // Why: an episode's autoplay is its own switch, apart from the chapters' "play the next one".
    fun observeEpisodeAutoPlayEnabled(): Flow<Boolean>

    suspend fun setEpisodeAutoPlayEnabled(isEnabled: Boolean)

    // Why: the wide layout of an episode's player, kept on the device: it depends on this screen, not on the person.
    fun observeEpisodeTheaterModeEnabled(): Flow<Boolean>

    suspend fun setEpisodeTheaterModeEnabled(isEnabled: Boolean)
}
