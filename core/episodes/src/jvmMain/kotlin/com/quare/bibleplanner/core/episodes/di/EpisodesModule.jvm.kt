package com.quare.bibleplanner.core.episodes.di

import com.quare.bibleplanner.core.episodes.data.model.EpisodeDownloadDirectory
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadKeeper
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadNotifier
import com.quare.bibleplanner.core.episodes.domain.coordinator.InProcessEpisodeDownloadKeeper
import com.quare.bibleplanner.core.episodes.domain.coordinator.SilentEpisodeDownloadNotifier
import com.quare.bibleplanner.core.utils.resolveAppDataDirectory
import kotlinx.io.files.Path
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformEpisodesModule: Module = module {
    single<EpisodeDownloadNotifier> { SilentEpisodeDownloadNotifier() }
    single<EpisodeDownloadKeeper> { InProcessEpisodeDownloadKeeper() }
    single { EpisodeDownloadDirectory(Path(resolveAppDataDirectory().path, EPISODE_DOWNLOADS_DIRECTORY)) }
}
