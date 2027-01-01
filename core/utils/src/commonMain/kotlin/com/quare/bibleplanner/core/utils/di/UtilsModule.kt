package com.quare.bibleplanner.core.utils.di

import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.url.EncodeUriComponent
import com.quare.bibleplanner.core.utils.url.EncodeUriComponentImpl
import org.koin.core.module.Module
import org.koin.dsl.module

val utilsModule = module {
    includes(platformDebugBuildModule)
    single { ApplicationScope() }
    factory<EncodeUriComponent> { EncodeUriComponentImpl() }
}

internal expect val platformDebugBuildModule: Module
