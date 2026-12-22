package com.quare.bibleplanner.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathDirectory
import platform.Foundation.NSUserDomainMask

actual fun createDataStore(
    name: String,
    isRefetchable: Boolean,
): DataStore<Preferences> = createCommonDataStore(
    name = name,
    producePath = { dataStoreFileName ->
        val directory = if (isRefetchable) NSCachesDirectory else NSDocumentDirectory
        "${resolveDirectory(directory)}/$dataStoreFileName"
    },
)

@OptIn(ExperimentalForeignApi::class)
private fun resolveDirectory(directory: NSSearchPathDirectory): String {
    val url = NSFileManager.defaultManager.URLForDirectory(
        directory = directory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null,
    )
    return requireNotNull(url?.path)
}
