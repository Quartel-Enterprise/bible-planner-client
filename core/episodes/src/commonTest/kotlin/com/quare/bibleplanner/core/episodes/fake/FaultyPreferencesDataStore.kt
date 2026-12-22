package com.quare.bibleplanner.core.episodes.fake

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** An in-memory data store whose reads and writes fail while [readError] or [writeError] is set. */
internal class FaultyPreferencesDataStore : DataStore<Preferences> {
    private val delegate = FakePreferencesDataStore(emptyPreferences())
    var readError: Exception? = null
    var writeError: Exception? = null

    override val data: Flow<Preferences>
        get() = readError?.let { error -> flow { throw error } } ?: delegate.data

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        writeError?.let { error -> throw error }
        return delegate.updateData(transform)
    }
}
