package com.quare.bibleplanner.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences

// Why: what the modules that keep a DataStore ask for, so a test or a sample run moves all of them at once.
fun interface DataStoreFactory {
    fun create(
        name: String,
        isRefetchable: Boolean,
    ): DataStore<Preferences>
}
