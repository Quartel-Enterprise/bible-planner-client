package com.quare.bibleplanner.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.quare.bibleplanner.core.utils.resolveSharedWithIosDataDirectory

actual fun createDataStore(name: String): DataStore<Preferences> = createCommonDataStore(
    name = name,
    producePath = { dataStoreFileName -> "${resolveSharedWithIosDataDirectory()}/$dataStoreFileName" },
)
