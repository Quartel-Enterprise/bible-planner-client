package com.quare.bibleplanner.core.verseannotations.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.datastore.read
import com.quare.bibleplanner.core.datastore.write
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.repository.LastHighlightColorRepository

internal class LastHighlightColorRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
) : LastHighlightColorRepository {
    private val lastColorKey = stringPreferencesKey("last_highlight_color")

    override suspend fun loadColor(): HighlightColor? = dataStore.read(lastColorKey)?.let(HighlightColor::fromKey)

    override suspend fun saveColor(color: HighlightColor) {
        dataStore.write(
            key = lastColorKey,
            value = color.key,
        )
    }
}
