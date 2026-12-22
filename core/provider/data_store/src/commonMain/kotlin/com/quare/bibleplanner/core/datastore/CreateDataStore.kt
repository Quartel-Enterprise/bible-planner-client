package com.quare.bibleplanner.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import okio.Path.Companion.toPath

private const val DATA_STORE_FILE_EXTENSION = ".preferences_pb"

/*
 * Why: each name is a file of its own (a localStorage entry on the web), so a large value kept in one isn't written
 * again with every preference changed in another. A name may be open once in the process: hold it in a single.
 * What can be fetched again stays out of the device's backups.
 */
expect fun createDataStore(
    name: String,
    isRefetchable: Boolean,
): DataStore<Preferences>

fun createCommonDataStore(
    name: String,
    producePath: (dataStoreFileName: String) -> String,
): DataStore<Preferences> = PreferenceDataStoreFactory.createWithPath(
    produceFile = { producePath("$name$DATA_STORE_FILE_EXTENSION").toPath() },
)
