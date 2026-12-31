package com.quare.bibleplanner.core.covers.di

import com.quare.bibleplanner.core.covers.data.datasource.GzipCoverTextCompressor
import com.quare.bibleplanner.core.covers.domain.model.BookFinaleSupport
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: not the cache, which the system may clear, and out of Auto Backup, since the covers download again.
internal actual val platformCoversModule: Module = module {
    single {
        createFileCoverStore(
            parent = androidContext().noBackupFilesDir.path,
            compressor = GzipCoverTextCompressor(),
        )
    }
    single { BookFinaleSupport(isDrawn = true) }
}
