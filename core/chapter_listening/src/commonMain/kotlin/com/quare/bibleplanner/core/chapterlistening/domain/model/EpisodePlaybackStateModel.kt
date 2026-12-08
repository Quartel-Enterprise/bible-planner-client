package com.quare.bibleplanner.core.chapterlistening.domain.model

data class EpisodePlaybackStateModel(
    val session: EpisodePlaybackSessionModel?,
    val speed: Float,
    val sleepTimer: ListeningSleepTimerModel,
)
