package com.quare.bibleplanner.core.covers.di

import com.quare.bibleplanner.core.covers.data.datasource.GzipCoverTextCompressor
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSupport
import com.quare.bibleplanner.core.utils.resolveAppDataDirectory
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformCoversModule: Module = module {
    single {
        createFileCoverStore(
            parent = resolveAppDataDirectory().path,
            compressor = GzipCoverTextCompressor(),
        )
    }
    // Why: the Windows app has no screen for it yet, and the route of its sheet would have nothing to open.
    single { BookFinaleSupport(isDrawn = false) }
}
