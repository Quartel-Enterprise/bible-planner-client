package com.quare.bibleplanner.core.chapterstudy.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import com.quare.bibleplanner.core.chapterstudy.domain.repository.StudyPaneRepository
import com.quare.bibleplanner.core.datastore.write
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class StudyPaneRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : StudyPaneRepository {
    private val isOpenKey = booleanPreferencesKey("reader_study_pane_open")

    // Why: the text has the window to itself until the person opens the pane, also when the file can't be read.
    override fun observeIsOpen(): Flow<Boolean> = dataStore.data
        .map { preferences -> preferences[isOpenKey] ?: false }
        .catch { emit(false) }
        .distinctUntilChanged()

    override suspend fun setOpen(isOpen: Boolean) {
        dataStore.write(
            key = isOpenKey,
            value = isOpen,
        )
    }
}
