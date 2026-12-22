package com.quare.bibleplanner.core.episodes.fake

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.quare.bibleplanner.core.provider.datastore.testing.FakePreferencesDataStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/**
 * An in-memory data store whose reads and writes fail while [readError] or [writeError] is set, and whose writes wait
 * for [writeGate] while there is one. Failed attempts are counted too.
 */
internal class FaultyPreferencesDataStore : DataStore<Preferences> {
    private val delegate = FakePreferencesDataStore(emptyPreferences())
    var readError: Exception? = null
    var writeError: Exception? = null
    var writeGate: CompletableDeferred<Unit>? = null
    var readAttempts = 0
        private set
    var writeAttempts = 0
        private set

    override val data: Flow<Preferences> = flow {
        readAttempts++
        readError?.let { error -> throw error }
        emitAll(delegate.data)
    }

    override suspend fun updateData(transform: suspend (Preferences) -> Preferences): Preferences {
        writeAttempts++
        writeGate?.await()
        writeError?.let { error -> throw error }
        return delegate.updateData(transform)
    }
}
