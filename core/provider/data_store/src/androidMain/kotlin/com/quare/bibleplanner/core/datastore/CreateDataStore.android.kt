package com.quare.bibleplanner.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import org.koin.java.KoinJavaComponent.getKoin

actual fun createDataStore(
    name: String,
    isRefetchable: Boolean,
): DataStore<Preferences> = createCommonDataStore(name) { dataStoreFileName ->
    val context = getKoin().get<Context>()
    val directory = if (isRefetchable) context.noBackupFilesDir else context.filesDir
    directory.resolve(dataStoreFileName).absolutePath
}
