package com.quare.bibleplanner.core.inappupdate.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.inappupdate.domain.PromptedVersionPreferences
import com.quare.bibleplanner.core.inappupdate.domain.model.PromptedVersionModel
import kotlinx.coroutines.flow.first

internal class PromptedVersionPreferencesImpl(
    private val dataStore: DataStore<Preferences>,
) : PromptedVersionPreferences {
    private val versionIdKey = stringPreferencesKey("update_prompt_version_id")
    private val promptCountKey = intPreferencesKey("update_prompt_version_prompt_count")

    override suspend fun getPromptedVersion(): PromptedVersionModel? {
        val preferences = dataStore.data.first()
        return PromptedVersionModel(
            versionId = preferences[versionIdKey] ?: return null,
            promptCount = preferences[promptCountKey] ?: return null,
        )
    }

    override suspend fun setPromptedVersion(promptedVersion: PromptedVersionModel) {
        dataStore.edit { preferences ->
            preferences[versionIdKey] = promptedVersion.versionId
            preferences[promptCountKey] = promptedVersion.promptCount
        }
    }
}
