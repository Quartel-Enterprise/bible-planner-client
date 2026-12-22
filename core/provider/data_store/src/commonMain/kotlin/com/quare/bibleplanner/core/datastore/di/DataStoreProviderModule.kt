package com.quare.bibleplanner.core.datastore.di

import com.quare.bibleplanner.core.datastore.DataStoreFactory
import com.quare.bibleplanner.core.datastore.createDataStore
import org.koin.dsl.module

private const val PREFERENCES_NAME = "prefs"

val dataStoreProviderModule = module {
    single<DataStoreFactory> { DataStoreFactory(::createDataStore) }
    single {
        get<DataStoreFactory>().create(
            name = PREFERENCES_NAME,
            isRefetchable = false,
        )
    }
}
