package com.quare.bibleplanner.core.legal.di

import com.quare.bibleplanner.core.legal.data.model.LegalTextDirectory
import com.quare.bibleplanner.core.utils.resolveAppDataDirectory
import kotlinx.io.files.Path
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformLegalModule: Module = module {
    single { LegalTextDirectory(Path(resolveAppDataDirectory().path, LEGAL_TEXTS_DIRECTORY)) }
}
