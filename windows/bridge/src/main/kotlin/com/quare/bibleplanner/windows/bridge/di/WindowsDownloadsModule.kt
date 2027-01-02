package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.books.domain.BibleVersionDownloadNotifier
import com.quare.bibleplanner.core.episodes.domain.coordinator.EpisodeDownloadNotifier
import com.quare.bibleplanner.windows.bridge.screen.downloads.WindowsBibleVersionDownloadNotifier
import com.quare.bibleplanner.windows.bridge.screen.downloads.WindowsDownloads
import com.quare.bibleplanner.windows.bridge.screen.downloads.WindowsEpisodeDownloadNotifier
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

internal val windowsDownloadsModule = module {
    singleOf(::WindowsDownloads)
    singleOf(::WindowsBibleVersionDownloadNotifier).bind<BibleVersionDownloadNotifier>()
    singleOf(::WindowsEpisodeDownloadNotifier).bind<EpisodeDownloadNotifier>()
}
