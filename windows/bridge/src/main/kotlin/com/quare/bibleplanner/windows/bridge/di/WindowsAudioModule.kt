package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.chapterlistening.domain.service.ChapterAudioPlayer
import com.quare.bibleplanner.core.chapterlistening.domain.service.ListeningMediaSession
import com.quare.bibleplanner.windows.bridge.screen.audio.AudioCommandQueue
import com.quare.bibleplanner.windows.bridge.screen.audio.WindowsAudioPlayer
import com.quare.bibleplanner.windows.bridge.screen.audio.WindowsMediaSession
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module
import kotlin.time.TimeSource

// Why: in place of the JVM's player, which decodes MP3 files alone and leaves Windows' media controls out.
internal val windowsAudioModule = module {
    singleOf(::AudioCommandQueue)
    single {
        WindowsAudioPlayer(
            queue = get(),
            timeSource = TimeSource.Monotonic,
        )
    }.bind<ChapterAudioPlayer>()
    singleOf(::WindowsMediaSession).bind<ListeningMediaSession>()
}
