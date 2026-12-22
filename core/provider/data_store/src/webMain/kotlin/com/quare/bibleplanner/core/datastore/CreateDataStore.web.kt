package com.quare.bibleplanner.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer

actual fun createDataStore(
    name: String,
    isRefetchable: Boolean,
): DataStore<Preferences> = PreferenceDataStoreFactory.create(
    storage = LocalStorage(
        serializer = PreferencesSerializer,
        name = name,
    ),
)
