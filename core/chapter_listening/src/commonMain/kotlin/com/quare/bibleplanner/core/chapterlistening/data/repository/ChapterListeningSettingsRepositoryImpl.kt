package com.quare.bibleplanner.core.chapterlistening.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSpeed
import com.quare.bibleplanner.core.chapterlistening.domain.repository.ChapterListeningSettingsRepository
import com.quare.bibleplanner.core.datastore.write
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ChapterListeningSettingsRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : ChapterListeningSettingsRepository {
    private val speedKey = floatPreferencesKey("listening_speed")
    private val autoNextEnabledKey = booleanPreferencesKey("listening_auto_next_enabled")
    private val wordHighlightEnabledKey = booleanPreferencesKey("listening_word_highlight_enabled")
    private val episodeAutoPlayEnabledKey = booleanPreferencesKey("episode_autoplay_enabled")
    private val episodeTheaterModeEnabledKey = booleanPreferencesKey("episode_theater_mode_enabled")

    // Why: each entry is a shortcut and its keys, "play_pause space k"; no key has a space in its name.
    private val episodeShortcutKeysKey = stringSetPreferencesKey("episode_shortcut_keys")

    override fun observe(): Flow<ChapterListeningSettingsModel> = dataStore.data.map { preferences ->
        ChapterListeningSettingsModel(
            speed = preferences[speedKey]?.let(
                ListeningSpeed::normalize,
            ) ?: ChapterListeningSettingsModel.DEFAULT_SPEED,
            isAutoNextEnabled = preferences[autoNextEnabledKey] != false,
            isWordHighlightEnabled = preferences[wordHighlightEnabledKey] != false,
        )
    }

    override suspend fun setSpeed(speed: Float) {
        dataStore.write(
            key = speedKey,
            value = ListeningSpeed.normalize(speed),
        )
    }

    override suspend fun setAutoNextEnabled(isEnabled: Boolean) {
        dataStore.write(
            key = autoNextEnabledKey,
            value = isEnabled,
        )
    }

    override suspend fun setWordHighlightEnabled(isEnabled: Boolean) {
        dataStore.write(
            key = wordHighlightEnabledKey,
            value = isEnabled,
        )
    }

    override fun observeEpisodeAutoPlayEnabled(): Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[episodeAutoPlayEnabledKey] != false }
        .distinctUntilChanged()

    override suspend fun setEpisodeAutoPlayEnabled(isEnabled: Boolean) {
        dataStore.write(
            key = episodeAutoPlayEnabledKey,
            value = isEnabled,
        )
    }

    override fun observeEpisodeTheaterModeEnabled(): Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[episodeTheaterModeEnabledKey] == true }
        .distinctUntilChanged()

    override suspend fun setEpisodeTheaterModeEnabled(isEnabled: Boolean) {
        dataStore.write(
            key = episodeTheaterModeEnabledKey,
            value = isEnabled,
        )
    }

    override fun observeEpisodeShortcutKeys(): Flow<Map<String, List<String>>> = dataStore.data
        .map { preferences ->
            preferences[episodeShortcutKeysKey].orEmpty().associate { entry ->
                val words = entry.split(KEY_SEPARATOR)
                words.first() to words.drop(1)
            }
        }.distinctUntilChanged()

    override suspend fun setEpisodeShortcutKeys(keys: Map<String, List<String>>) {
        dataStore.write(
            key = episodeShortcutKeysKey,
            value = keys
                .map { (shortcut, shortcutKeys) ->
                    (listOf(shortcut) + shortcutKeys).joinToString(KEY_SEPARATOR)
                }.toSet(),
        )
    }

    private companion object {
        const val KEY_SEPARATOR = " "
    }
}
