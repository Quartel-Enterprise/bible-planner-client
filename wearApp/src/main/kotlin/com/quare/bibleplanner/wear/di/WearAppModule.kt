package com.quare.bibleplanner.wear.di

import com.quare.bibleplanner.core.provider.room.db.getDatabaseBuilder
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

internal val wearAppModule: Module = module {
    single { getDatabaseBuilder(androidContext()) }
}
