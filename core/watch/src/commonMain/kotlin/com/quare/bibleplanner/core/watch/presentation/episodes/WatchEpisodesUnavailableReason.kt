package com.quare.bibleplanner.core.watch.presentation.episodes

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel

enum class WatchEpisodesUnavailableReason {
    NO_CONNECTION,
    UNAVAILABLE,
}

internal fun EpisodeFailureModel.toUnavailableReason(): WatchEpisodesUnavailableReason =
    if (this == EpisodeFailureModel.NO_CONNECTION) {
        WatchEpisodesUnavailableReason.NO_CONNECTION
    } else {
        WatchEpisodesUnavailableReason.UNAVAILABLE
    }
