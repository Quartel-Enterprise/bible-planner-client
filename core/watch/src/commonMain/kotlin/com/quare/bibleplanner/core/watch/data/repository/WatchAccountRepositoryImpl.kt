package com.quare.bibleplanner.core.watch.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.domain.repository.WatchAccountRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class WatchAccountRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : WatchAccountRepository {
    private val stateKey = stringPreferencesKey(STATE_KEY)

    override fun observeState(): Flow<WatchAccountState> = dataStore.data
        .map { preferences ->
            WatchAccountState.entries.find { state -> state.name == preferences[stateKey] }
                ?: WatchAccountState.NEVER_CONNECTED
        }.distinctUntilChanged()

    override suspend fun setState(state: WatchAccountState) {
        dataStore.edit { preferences -> preferences[stateKey] = state.name }
    }

    private companion object {
        const val STATE_KEY = "watch_account_state"
    }
}
