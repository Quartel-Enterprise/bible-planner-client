package com.quare.bibleplanner.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.quare.bibleplanner.core.utils.resolveAppCacheDirectory
import com.quare.bibleplanner.core.utils.resolveSharedWithIosDataDirectory

actual fun createDataStore(
    name: String,
    isRefetchable: Boolean,
): DataStore<Preferences> = createCommonDataStore(
    name = name,
    producePath = { dataStoreFileName ->
        val directory = if (isRefetchable) resolveAppCacheDirectory() else resolveSharedWithIosDataDirectory()
        "$directory/$dataStoreFileName"
    },
)
