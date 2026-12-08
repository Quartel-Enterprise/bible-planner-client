package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.episodes.data.mapper.toEpisodeFileCacheKey
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSleepTimerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTranscriptLineUiModel
import kotlin.time.DurationUnit

// Why: a Duration reaches Swift as an encoded Long, so the SwiftUI episode player reads its times as seconds.
object NativeEpisodePlayer {
    fun getPositionSeconds(state: EpisodePlayerUiState.Loaded): Double = state.position.toDouble(DurationUnit.SECONDS)

    fun getDurationSeconds(state: EpisodePlayerUiState.Loaded): Double = state.duration.toDouble(DurationUnit.SECONDS)

    fun getStartSeconds(line: EpisodeTranscriptLineUiModel): Double = line.start.toDouble(DurationUnit.SECONDS)

    fun getRemainingSeconds(sleepTimer: EpisodeSleepTimerUiModel): Double? =
        sleepTimer.remaining?.toDouble(DurationUnit.SECONDS)

    // Why: the extension reaches Swift only by a generated name; the image cache keys a scene without its grant.
    fun getImageCacheKey(url: String): String = url.toEpisodeFileCacheKey()
}
