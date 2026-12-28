package com.quare.bibleplanner.core.provider.datastore.testing

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakePreferencesDataStore(
    initial: Preferences,
    // Why: the fake writes at once, so a test of concurrent or cancelled callers suspends here, as a real store does.
    beforeWrite: suspend () -> Unit = {},
) : DataStore<Preferences> {
    private val awaitWriteTurn = beforeWrite
    private val state = MutableStateFlow(initial)

    override val data: Flow<Preferences> = state

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        awaitWriteTurn()
        return transform(state.value).also { updated -> state.value = updated }
    }
}
