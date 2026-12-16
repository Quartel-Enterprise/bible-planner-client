package com.quare.bibleplanner.feature.syncstatus.di

import com.quare.bibleplanner.feature.syncstatus.presentation.viewmodel.SyncStatusMemory
import com.quare.bibleplanner.feature.syncstatus.presentation.viewmodel.SyncStatusViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val syncStatusModule = module {
    single { SyncStatusMemory() }
    viewModelOf(::SyncStatusViewModel)
}
