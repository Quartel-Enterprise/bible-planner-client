package com.quare.bibleplanner.core.legal.di

import com.quare.bibleplanner.core.legal.data.model.LegalTextDirectory
import kotlinx.io.files.Path
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

// Why: Application Support, not Caches, so iOS never purges the text a person reads offline.
internal actual val platformLegalModule: Module = module {
    single {
        val applicationSupport = NSSearchPathForDirectoriesInDomains(
            directory = NSApplicationSupportDirectory,
            domainMask = NSUserDomainMask,
            expandTilde = true,
        ).first() as String
        LegalTextDirectory(Path(applicationSupport, LEGAL_TEXTS_DIRECTORY))
    }
}
