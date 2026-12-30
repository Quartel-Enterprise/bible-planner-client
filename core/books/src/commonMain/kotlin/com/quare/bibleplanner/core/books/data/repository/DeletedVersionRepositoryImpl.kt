package com.quare.bibleplanner.core.books.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.quare.bibleplanner.core.books.domain.repository.DeletedVersionRepository
import com.quare.bibleplanner.core.datastore.write
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class DeletedVersionRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : DeletedVersionRepository {
    private val hasDeletedVersionKey = booleanPreferencesKey("has_deleted_bible_version")

    override fun observeHasDeletedVersion(): Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[hasDeletedVersionKey] == true }
        .distinctUntilChanged()

    override suspend fun setVersionDeleted() {
        dataStore.write(
            key = hasDeletedVersionKey,
            value = true,
        )
    }
}
