package com.quare.bibleplanner.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.quare.bibleplanner.core.utils.resolveAppCacheDirectory
import com.quare.bibleplanner.core.utils.resolveUserDirectory
import platform.Foundation.NSDocumentDirectory

actual fun createDataStore(
    name: String,
    isRefetchable: Boolean,
): DataStore<Preferences> = createCommonDataStore(
    name = name,
    producePath = { dataStoreFileName ->
        // Why: Documents is where the iPhone and iPad app left its preferences, for the reason getDatabaseBuilder gives.
        val directory = if (isRefetchable) resolveAppCacheDirectory() else resolveUserDirectory(NSDocumentDirectory)
        "$directory/$dataStoreFileName"
    },
)
