package com.quare.bibleplanner.core.chapterlistening.domain.model

enum class EpisodePlaybackStatusModel {
    PREPARING,
    PLAYING,
    PAUSED,
    INTERRUPTED,
    FINISHED,
    UNAVAILABLE,
    ;

    // Why: the episode goes on from where it is, while one that ended or failed has to be started again.
    val isLoaded: Boolean
        get() = this == PREPARING || this == PLAYING || this == PAUSED || this == INTERRUPTED
}
