package com.quare.bibleplanner.core.devices.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.datastore.read
import kotlin.uuid.Uuid

internal class DeviceIdProvider(
    private val dataStore: DataStore<Preferences>,
) {
    private val deviceIdKey = stringPreferencesKey("device_installation_id")

    suspend fun getOrCreate(): String = dataStore.read(deviceIdKey) ?: create()

    /*
     * Why: on the first sign-in several callers find no id at once. Checking again inside the edit, which the
     * store runs one at a time, makes them all end up with the same id.
     */
    private suspend fun create(): String {
        val preferences = dataStore.edit { preferences ->
            if (deviceIdKey !in preferences) preferences[deviceIdKey] = Uuid.random().toString()
        }
        return checkNotNull(preferences[deviceIdKey])
    }
}
