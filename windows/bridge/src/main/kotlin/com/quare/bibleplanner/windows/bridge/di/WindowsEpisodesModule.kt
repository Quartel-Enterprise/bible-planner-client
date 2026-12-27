package com.quare.bibleplanner.windows.bridge.di

import com.quare.bibleplanner.core.chapterlistening.domain.episode.IsEpisodePlayerScreenAvailable
import org.koin.dsl.module

// Why: the app draws the player's page, which the JVM has none of otherwise.
internal val windowsEpisodesModule = module {
    factory { IsEpisodePlayerScreenAvailable { true } }
}
