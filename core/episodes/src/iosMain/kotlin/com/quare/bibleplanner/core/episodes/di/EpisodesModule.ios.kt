package com.quare.bibleplanner.core.episodes.di

import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSUserDomainMask

// Why: Application Support, not Caches, so iOS never purges a download the person kept for offline.
internal actual val platformEpisodesModule: Module = module {
    single {
        val applicationSupport = NSSearchPathForDirectoriesInDomains(
            directory = NSApplicationSupportDirectory,
            domainMask = NSUserDomainMask,
            expandTilde = true,
        ).first() as String
        createExcludedFromBackupDirectory(applicationSupport)
    }
}
