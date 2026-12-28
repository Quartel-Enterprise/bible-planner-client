package com.quare.bibleplanner.core.devices.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.quare.bibleplanner.core.datastore.readOrCreate
import kotlin.uuid.Uuid

internal class DeviceIdProvider(
    private val dataStore: DataStore<Preferences>,
) {
    private val deviceIdKey = stringPreferencesKey("device_installation_id")

    suspend fun getOrCreate(): String = dataStore.readOrCreate(deviceIdKey) { Uuid.random().toString() }
}
