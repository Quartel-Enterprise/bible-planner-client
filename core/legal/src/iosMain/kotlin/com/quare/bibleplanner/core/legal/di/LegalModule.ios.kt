package com.quare.bibleplanner.core.legal.di

import com.quare.bibleplanner.core.utils.resolveAppDataDirectory
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformLegalModule: Module = module {
    single { createLegalTextDirectory(resolveAppDataDirectory()) }
}
