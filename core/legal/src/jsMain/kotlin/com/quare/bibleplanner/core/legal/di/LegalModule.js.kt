package com.quare.bibleplanner.core.legal.di

import com.quare.bibleplanner.core.legal.data.model.LegalTextDirectory
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: the web opens the site's pages, so it never has a text to keep.
internal actual val platformLegalModule: Module = module {
    single { LegalTextDirectory(path = null) }
}
