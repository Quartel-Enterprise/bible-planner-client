package com.quare.bibleplanner.core.utils.di

import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.mail.EncodeMailtoComponent
import com.quare.bibleplanner.core.utils.mail.EncodeMailtoComponentImpl
import org.koin.core.module.Module
import org.koin.dsl.module

val utilsModule = module {
    includes(platformDebugBuildModule)
    single { ApplicationScope() }
    factory<EncodeMailtoComponent> { EncodeMailtoComponentImpl() }
}

internal expect val platformDebugBuildModule: Module
