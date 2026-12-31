package com.quare.bibleplanner.core.covers.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.quare.bibleplanner.core.covers.domain.repository.CoverSettingsRepository
import com.quare.bibleplanner.core.datastore.write
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class CoverSettingsRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : CoverSettingsRepository {
    private val animationsEnabledKey = booleanPreferencesKey("cover_animations_enabled")

    override fun observeAnimationsEnabled(): Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[animationsEnabledKey] != false }
        .distinctUntilChanged()

    override suspend fun setAnimationsEnabled(isEnabled: Boolean) {
        dataStore.write(
            key = animationsEnabledKey,
            value = isEnabled,
        )
    }
}
