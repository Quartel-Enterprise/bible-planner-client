package com.quare.bibleplanner.core.chapterlistening.di

import com.quare.bibleplanner.core.chapterlistening.data.model.ChapterAudioCacheDirectory
import com.quare.bibleplanner.core.chapterlistening.data.service.AndroidChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.data.service.AndroidListeningMediaSession
import com.quare.bibleplanner.core.chapterlistening.data.service.ListeningPlayer
import com.quare.bibleplanner.core.chapterlistening.data.service.ListeningPlayerEvents
import com.quare.bibleplanner.core.chapterlistening.data.service.createListeningExoPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import com.quare.bibleplanner.core.utils.isRunningOnWatch
import kotlinx.io.files.Path
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

// Why: a watch has a few gigabytes for everything; this still keeps a week of readings.
private const val WATCH_CACHE_MAX_BYTES = 100L * 1024 * 1024

internal actual val platformChapterListeningModule: Module = module {
    fileChapterAudioCache(getMaxBytes = { if (isRunningOnWatch) WATCH_CACHE_MAX_BYTES else CACHE_MAX_BYTES })
    single { ChapterAudioCacheDirectory(Path(androidContext().cacheDir.path, CHAPTER_AUDIO_DIRECTORY)) }
    single { createListeningExoPlayer(androidContext()) }
    singleOf(::ListeningPlayerEvents)
    singleOf(::ListeningPlayer)
    single<ChapterAudioPlayer> { AndroidChapterAudioPlayer(createPlayer = { get() }) }
    single<ListeningMediaSession> {
        AndroidListeningMediaSession(
            context = androidContext(),
            events = get(),
            createPlayer = { get() },
        )
    }
}
