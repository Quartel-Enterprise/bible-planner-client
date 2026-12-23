package com.quare.bibleplanner.core.chapterlistening.di

import com.quare.bibleplanner.core.chapterlistening.data.model.ChapterAudioCacheDirectory
import com.quare.bibleplanner.core.chapterlistening.data.service.AppleChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.data.service.WatchosAudioSession
import com.quare.bibleplanner.core.chapterlistening.data.service.WatchosListeningMediaSession
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import com.quare.bibleplanner.core.utils.resolveUserDirectory
import kotlinx.io.files.Path
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import platform.Foundation.NSCachesDirectory

internal actual val platformChapterListeningModule: Module = module {
    fileChapterAudioCache(getMaxBytes = { WATCH_CACHE_MAX_BYTES })
    single { ChapterAudioCacheDirectory(Path(resolveUserDirectory(NSCachesDirectory), CHAPTER_AUDIO_DIRECTORY)) }
    singleOf(::AppleChapterAudioPlayer).bind<ChapterAudioPlayer>()
    singleOf(::WatchosAudioSession)
    singleOf(::WatchosListeningMediaSession).bind<ListeningMediaSession>()
}
