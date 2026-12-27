package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import kotlinx.serialization.Serializable

// Why: percent goes from 0 to 100, and is null while the episode can't load.
@Serializable
internal data class EpisodePlayingState(
    val title: String,
    val seriesTitle: String,
    val episodeNumber: Int,
    val status: EpisodePlayerStatus,
    val percent: Float?,
)
