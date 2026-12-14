package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel

// Why: the playback with the episode the player saw end while shown, worked out together so no reader sees one alone.
internal data class EpisodeEndingModel(
    val playback: EpisodePlaybackStateModel,
    val episodeNumber: Int,
    val hasEnded: Boolean,
    val endedHereEpisodeNumber: Int?,
)
