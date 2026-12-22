package com.quare.bibleplanner.core.chapterlistening.di

import com.quare.bibleplanner.core.chapterlistening.data.datasource.BrowserChapterAudioCacheDataSource
import com.quare.bibleplanner.core.chapterlistening.data.datasource.ChapterAudioCacheDataSource
import com.quare.bibleplanner.core.chapterlistening.data.service.BrowserAudioInterruptions
import com.quare.bibleplanner.core.chapterlistening.data.service.BrowserChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.data.service.BrowserEpisodeVolume
import com.quare.bibleplanner.core.chapterlistening.data.service.BrowserListeningMediaSession
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

// Why: the chapters stay in the page's memory, so the cap is lower than the disk cache's on the other platforms.
private const val BROWSER_CACHE_MAX_BYTES = 60L * 1024 * 1024

internal actual val platformChapterListeningModule: Module = module {
    single<ChapterAudioCacheDataSource> {
        BrowserChapterAudioCacheDataSource(
            maxBytes = BROWSER_CACHE_MAX_BYTES,
            currentTimestampProvider = get(),
        )
    }
    singleOf(::BrowserAudioInterruptions)
    singleOf(::BrowserEpisodeVolume)
    singleOf(::BrowserChapterAudioPlayer).bind<ChapterAudioPlayer>()
    singleOf(::BrowserListeningMediaSession).bind<ListeningMediaSession>()
}
