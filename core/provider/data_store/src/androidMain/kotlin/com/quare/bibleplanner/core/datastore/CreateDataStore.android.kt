package com.quare.bibleplanner.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import org.koin.java.KoinJavaComponent.getKoin

actual fun createDataStore(name: String): DataStore<Preferences> = createCommonDataStore(name) { dataStoreFileName ->
    getKoin()
        .get<Context>()
        .filesDir
        .resolve(dataStoreFileName)
        .absolutePath
}
