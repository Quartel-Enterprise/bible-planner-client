package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus

// Why: the player and the mini player draw an episode's state alike.
internal fun EpisodePlaybackStatusModel.toPlayerStatus(): EpisodePlayerStatus = when (this) {
    EpisodePlaybackStatusModel.PREPARING -> EpisodePlayerStatus.LOADING
    EpisodePlaybackStatusModel.PLAYING -> EpisodePlayerStatus.PLAYING
    EpisodePlaybackStatusModel.PAUSED, EpisodePlaybackStatusModel.INTERRUPTED -> EpisodePlayerStatus.PAUSED
    EpisodePlaybackStatusModel.FINISHED -> EpisodePlayerStatus.ENDED
    EpisodePlaybackStatusModel.UNAVAILABLE -> EpisodePlayerStatus.FAILED
}
