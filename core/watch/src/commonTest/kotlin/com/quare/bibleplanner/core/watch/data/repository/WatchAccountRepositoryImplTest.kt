package com.quare.bibleplanner.core.watch.data.repository

import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class WatchAccountRepositoryImplTest {
    private lateinit var dataStore: FakePreferencesDataStore
    private lateinit var repository: WatchAccountRepositoryImpl

    @Test
    fun `GIVEN a new watch WHEN observing the account THEN nobody ever connected it`() = runTest {
        // Given
        prepareScenario()

        // When
        val state = repository.observeState().first()

        // Then
        assertEquals(WatchAccountState.NEVER_CONNECTED, state)
    }

    @Test
    fun `GIVEN each saved state WHEN the app starts again THEN reads the same state`() = runTest {
        // Given
        prepareScenario()

        // When
        val restoredStates = WatchAccountState.entries.map { state ->
            repository.setState(state)
            WatchAccountRepositoryImpl(dataStore).observeState().first()
        }

        // Then
        assertEquals(WatchAccountState.entries.toList(), restoredStates)
    }

    @Test
    fun `GIVEN a saved state this version does not know WHEN observing the account THEN nobody ever connected it`() =
        runTest {
            // Given
            prepareScenario(preferencesOf(stringPreferencesKey(STATE_KEY) to "PAUSED"))

            // When
            val state = repository.observeState().first()

            // Then
            assertEquals(WatchAccountState.NEVER_CONNECTED, state)
        }

    @Test
    fun `GIVEN an account that connected WHEN its session ends THEN still knows whose data it is`() = runTest {
        // Given
        prepareScenario()
        repository.setConnected(USER_ID)
        val connectedState = repository.observeState().first()

        // When
        repository.setState(WatchAccountState.INTERRUPTED)

        // Then
        assertEquals(WatchAccountState.CONNECTED, connectedState)
        assertEquals(USER_ID, repository.getLastConnectedUserId())
    }

    private fun prepareScenario(preferences: Preferences = preferencesOf()) {
        dataStore = FakePreferencesDataStore(preferences)
        repository = WatchAccountRepositoryImpl(dataStore)
    }

    private companion object {
        const val STATE_KEY = "watch_account_state"
        const val USER_ID = "user-1"
    }
}
