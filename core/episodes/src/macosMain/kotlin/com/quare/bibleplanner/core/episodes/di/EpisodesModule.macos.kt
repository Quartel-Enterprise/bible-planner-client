package com.quare.bibleplanner.core.episodes.di

import com.quare.bibleplanner.core.utils.resolveAppDataDirectory
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.episodes.domain.coordinator.InProcessEpisodeDownloadKeeper
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformEpisodesModule: Module = module {
    single<EpisodeDownloadKeeper> { InProcessEpisodeDownloadKeeper() }
    single { createExcludedFromBackupDirectory(resolveAppDataDirectory()) }
}
