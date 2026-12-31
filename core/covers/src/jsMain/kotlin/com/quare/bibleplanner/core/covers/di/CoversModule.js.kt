package com.quare.bibleplanner.core.covers.di

import com.quare.bibleplanner.core.covers.data.datasource.BrowserCoverStore
import com.quare.bibleplanner.core.covers.data.datasource.CoverStore
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSupport
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal actual val platformCoversModule: Module = module {
    singleOf(::BrowserCoverStore).bind<CoverStore>()
    single { BookFinaleSupport(isDrawn = true) }
}
