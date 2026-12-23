package com.quare.bibleplanner.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.quare.bibleplanner.core.utils.resolveUserDirectory
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory

// Why: iOS and watchOS always run sandboxed; the Mac keeps its caches in a folder of its own, so it doesn't use this.
internal fun createSandboxedDataStore(
    name: String,
    isRefetchable: Boolean,
): DataStore<Preferences> = createCommonDataStore(
    name = name,
    producePath = { dataStoreFileName ->
        val directory = if (isRefetchable) NSCachesDirectory else NSDocumentDirectory
        "${resolveUserDirectory(directory)}/$dataStoreFileName"
    },
)
