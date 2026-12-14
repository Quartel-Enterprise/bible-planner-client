package com.quare.bibleplanner.core.episodes.di

import com.quare.bibleplanner.core.episodes.data.model.EpisodeDownloadDirectory
import com.quare.bibleplanner.core.utils.resolveAppDataDirectory
import kotlinx.io.files.Path
import org.koin.core.module.Module
import org.koin.dsl.module

internal actual val platformEpisodesModule: Module = module {
    single { EpisodeDownloadDirectory(Path(resolveAppDataDirectory().path, EPISODE_DOWNLOADS_DIRECTORY)) }
}
