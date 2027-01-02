package com.quare.bibleplanner.core.episodes.di

import com.quare.bibleplanner.core.episodes.data.model.EpisodeDownloadDirectory
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadNotifier
import com.quare.bibleplanner.core.episodes.domain.coordinator.InProcessEpisodeDownloadKeeper
import com.quare.bibleplanner.core.episodes.domain.coordinator.SilentEpisodeDownloadNotifier
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: a browser has no file system for an episode's audio, so the web streams every episode.
internal actual val platformEpisodesModule: Module = module {
    single<EpisodeDownloadNotifier> { SilentEpisodeDownloadNotifier() }
    single<EpisodeDownloadKeeper> { InProcessEpisodeDownloadKeeper() }
    single { EpisodeDownloadDirectory(path = null) }
}
