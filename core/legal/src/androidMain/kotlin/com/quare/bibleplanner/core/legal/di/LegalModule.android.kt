package com.quare.bibleplanner.core.legal.di

import com.quare.bibleplanner.core.legal.data.model.LegalTextDirectory
import kotlinx.io.files.Path
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: not the cache, which the system may clear, and out of Auto Backup, since the texts download again.
internal actual val platformLegalModule: Module = module {
    single { LegalTextDirectory(Path(androidContext().noBackupFilesDir.path, LEGAL_TEXTS_DIRECTORY)) }
}
