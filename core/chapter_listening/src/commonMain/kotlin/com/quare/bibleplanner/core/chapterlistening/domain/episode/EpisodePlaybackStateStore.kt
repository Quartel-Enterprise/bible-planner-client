package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.chapterlistening.domain.controller.ListeningSleepTimerHost
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningEventModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

internal class EpisodePlaybackStateStore : ListeningSleepTimerHost {
    val state: StateFlow<EpisodePlaybackStateModel>
        field = MutableStateFlow(
            EpisodePlaybackStateModel(
                session = null,
                speed = ChapterListeningSettingsModel.DEFAULT_SPEED,
                sleepTimer = ListeningSleepTimerModel.Off,
            ),
        )

    val events: SharedFlow<ChapterListeningEventModel>
        field = MutableSharedFlow<ChapterListeningEventModel>(extraBufferCapacity = 1)

    val session: EpisodePlaybackSessionModel?
        get() = state.value.session

    override val sleepTimer: ListeningSleepTimerModel
        get() = state.value.sleepTimer

    override val isPlaying: Boolean
        get() = state.value.session?.status == EpisodePlaybackStatusModel.PLAYING

    override val speed: Float
        get() = state.value.speed

    override fun setSleepTimer(timer: ListeningSleepTimerModel) {
        state.update { it.copy(sleepTimer = timer) }
    }

    override suspend fun emitSleepTimerEnded() {
        events.emit(ChapterListeningEventModel.SleepTimerEnded)
    }

    fun update(transform: (EpisodePlaybackStateModel) -> EpisodePlaybackStateModel) {
        state.update(transform)
    }

    fun updateSession(transform: (EpisodePlaybackSessionModel) -> EpisodePlaybackSessionModel) {
        state.update { current -> current.copy(session = current.session?.let(transform)) }
    }
}
