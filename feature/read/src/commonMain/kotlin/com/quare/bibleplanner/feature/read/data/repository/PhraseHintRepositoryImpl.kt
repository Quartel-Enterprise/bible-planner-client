package com.quare.bibleplanner.feature.read.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.quare.bibleplanner.core.datastore.write
import com.quare.bibleplanner.feature.read.domain.repository.PhraseHintRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class PhraseHintRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : PhraseHintRepository {
    private val seenKey = booleanPreferencesKey("reader_phrase_hint_seen")

    override fun observeIsPending(): Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[seenKey] != true }
        .distinctUntilChanged()

    override suspend fun setAsSeen() {
        dataStore.write(
            key = seenKey,
            value = true,
        )
    }
}
