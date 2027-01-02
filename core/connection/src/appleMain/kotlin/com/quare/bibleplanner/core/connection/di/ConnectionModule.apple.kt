package com.quare.bibleplanner.core.connection.di

import com.quare.bibleplanner.core.connection.domain.usecase.IsBehindCaptivePortal
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformConnectionModule: Module = module {
    factory { IsBehindCaptivePortal { false } }
}
