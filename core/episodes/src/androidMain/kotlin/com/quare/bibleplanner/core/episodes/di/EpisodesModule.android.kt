package com.quare.bibleplanner.core.episodes.di

import com.quare.bibleplanner.core.episodes.data.model.EpisodeDownloadDirectory
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadNotifier
import com.quare.bibleplanner.core.episodes.domain.coordinator.SilentEpisodeDownloadNotifier
import kotlinx.io.files.Path
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

// Why: kept out of the cache (never cleared) and of Auto Backup, whose 25 MB a single episode would fill.
internal actual val platformEpisodesModule: Module = module {
    single<EpisodeDownloadNotifier> { SilentEpisodeDownloadNotifier() }
    single { EpisodeDownloadDirectory(Path(androidContext().noBackupFilesDir.path, EPISODE_DOWNLOADS_DIRECTORY)) }
}
