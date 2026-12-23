package com.quare.bibleplanner.core.episodes.di

import com.quare.bibleplanner.core.utils.resolveUserDirectory
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSApplicationSupportDirectory

internal actual val platformEpisodesModule: Module = module {
    single { createEpisodeDownloadDirectory(resolveUserDirectory(NSApplicationSupportDirectory)) }
}
