package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Duration

// Why: an episode plays on chapter listening's player, so starting one pauses a chapter and the other way round.
interface EpisodePlaybackController {
    val isSupported: Boolean
    val state: StateFlow<EpisodePlaybackStateModel>
    val events: Flow<ChapterListeningEventModel>

    // Why: the stage draws its frames from the player's live position, finer than the state's 200 ms ticks.
    val currentPosition: Duration

    fun startEpisode(request: EpisodePlaybackRequestModel)

    fun togglePlayPause()

    fun seekTo(position: Duration)

    fun skipForward()

    fun skipBackward()

    fun setSpeed(speed: Float)

    fun setSleepTimer(option: ListeningSleepTimerOption)

    fun stop()
}
