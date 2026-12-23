package com.quare.bibleplanner.core.chapterlistening.testing

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackRequestModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlin.time.Duration

class FakeEpisodePlaybackController : EpisodePlaybackController {
    override val isSupported: Boolean = true
    override val state: MutableStateFlow<EpisodePlaybackStateModel> = MutableStateFlow(
        EpisodePlaybackStateModel(
            session = null,
            speed = 1f,
            sleepTimer = ListeningSleepTimerModel.Off,
        ),
    )
    override val events: Flow<ChapterListeningEventModel> = emptyFlow()
    override var currentPosition: Duration = Duration.ZERO
    val startedRequests = mutableListOf<EpisodePlaybackRequestModel>()
    val seekPositions = mutableListOf<Duration>()
    val speeds = mutableListOf<Float>()
    val sleepTimerOptions = mutableListOf<ListeningSleepTimerOption>()
    var toggleCount = 0
        private set
    var skipForwardCount = 0
        private set
    var skipBackwardCount = 0
        private set
    var stopCount = 0
        private set

    fun setSession(session: EpisodePlaybackSessionModel?) {
        state.value = state.value.copy(session = session)
    }

    override fun startEpisode(request: EpisodePlaybackRequestModel) {
        startedRequests += request
    }

    override fun togglePlayPause() {
        toggleCount++
    }

    override fun seekTo(position: Duration) {
        seekPositions += position
    }

    override fun skipForward() {
        skipForwardCount++
    }

    override fun skipBackward() {
        skipBackwardCount++
    }

    override fun setSpeed(speed: Float) {
        speeds += speed
    }

    override fun setSleepTimer(option: ListeningSleepTimerOption) {
        sleepTimerOptions += option
    }

    override fun stop() {
        stopCount++
    }
}
