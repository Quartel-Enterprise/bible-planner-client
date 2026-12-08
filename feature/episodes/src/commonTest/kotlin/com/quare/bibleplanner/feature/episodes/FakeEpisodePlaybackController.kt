package com.quare.bibleplanner.feature.episodes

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

internal class FakeEpisodePlaybackController : EpisodePlaybackController {
    override val isSupported: Boolean = true
    override val state: MutableStateFlow<EpisodePlaybackStateModel> = MutableStateFlow(
        EpisodePlaybackStateModel(
            session = null,
            speed = 1f,
            sleepTimer = ListeningSleepTimerModel.Off,
        ),
    )
    override val events: Flow<ChapterListeningEventModel> = emptyFlow()
    override val currentPosition: Duration = Duration.ZERO
    val startedRequests = mutableListOf<EpisodePlaybackRequestModel>()
    var toggleCount = 0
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

    override fun seekTo(position: Duration): Unit = error("unused")

    override fun skipForward(): Unit = error("unused")

    override fun skipBackward(): Unit = error("unused")

    override fun setSpeed(speed: Float): Unit = error("unused")

    override fun setSleepTimer(option: ListeningSleepTimerOption): Unit = error("unused")

    override fun stop(): Unit = error("unused")
}
